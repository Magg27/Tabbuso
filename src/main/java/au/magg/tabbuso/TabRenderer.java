package au.magg.tabbuso;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.scoreboard.ReadableScoreboardScore;
import net.minecraft.scoreboard.ScoreHolder;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardCriterion;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.number.StyledNumberFormat;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.world.GameMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TabRenderer {
    @FunctionalInterface
    public interface LatencyDrawer {
        void draw(DrawContext context, int width, int x, int y, PlayerListEntry entry);
    }

    private record Row(PlayerListEntry entry, OrderedText name, int nameWidth, OrderedText score, int scoreWidth, SkinTextures skin, int color) {}
    private record Line(OrderedText text, int width) {}

    private static final Logger LOGGER = LoggerFactory.getLogger("Tabbuso");
    private static final long REFRESH = 250_000_000L;
    private static final int ROW_HEIGHT = 9;
    private static final int GAP = 5;
    private static final boolean NAMES = Boolean.parseBoolean(System.getProperty("tabbuso.names", "true"));
    private static final boolean SHADOW = Boolean.parseBoolean(System.getProperty("tabbuso.shadow", "true"));
    private static final boolean BACKGROUNDS = Boolean.parseBoolean(System.getProperty("tabbuso.backgrounds", "true"));
    private static final boolean LATENCY = Boolean.parseBoolean(System.getProperty("tabbuso.latency", "true"));
    private long fontEpoch = -1;
    private long textureGeneration;
    private boolean animatedText;
    private final TabRenderBenchmark benchmark = new TabRenderBenchmark(
        Boolean.getBoolean("tabbuso.benchmark") || java.nio.file.Files.isRegularFile(java.nio.file.Path.of("config", "tabbuso-benchmark.flag")),
        LOGGER::info);
    private final MinecraftClient client;
    private final PlayerListHud hud;
    private final Comparator<PlayerListEntry> ordering;
    private final LatencyDrawer latency;
    private final Backend backend;
    private final PlayerBuffer buffer = new PlayerBuffer();
    private final ArrayList<PlayerListEntry> entries = new ArrayList<>();
    private final ArrayList<Row> rows = new ArrayList<>();
    private final ArrayList<Line> headerLines = new ArrayList<>();
    private final ArrayList<Line> footerLines = new ArrayList<>();
    private final int maxPlayers = Math.min(PlayerBuffer.MAX_PLAYERS, Math.max(0, Integer.getInteger("tabbuso.maxPlayers", 0)));
    private final int maxRows = Math.min(1000, Math.max(1, Integer.getInteger("tabbuso.maxRows", 40)));
    private final int adaptiveDivisor = Math.min(1000, Math.max(1, Integer.getInteger("tabbuso.adaptiveDivisor", 5)));
    private final boolean adaptive = Boolean.getBoolean("tabbuso.adaptive");
    private final boolean heads = Boolean.parseBoolean(System.getProperty("tabbuso.heads", "true"));
    private final float preferredScale = readScale();
    private ClientPlayNetworkHandler connection;
    private ScoreboardObjective lastObjective;
    private Text lastHeader;
    private Text lastFooter;
    private long nextRefresh;
    private long nextLog;
    private int screenWidth;
    private int screenHeight;
    private int cellWidth;
    private int gridWidth;
    private int contentWidth;
    private int gridY;
    private int footerY;
    private int totalHeight;
    private float scale;
    private boolean drawHeads;
    private boolean fallbackLogged;

    public TabRenderer(MinecraftClient client, PlayerListHud hud, Comparator<PlayerListEntry> ordering, LatencyDrawer latency) {
        this.client = client;
        this.hud = hud;
        this.ordering = ordering;
        this.latency = latency;
        this.backend = NativeEngine.backend();
        LOGGER.info("[Tabbuso renderer] replacement initialized backend={} maxRows={} maxPlayers={} preferredScale={}", backend.name(), maxRows, maxPlayers, preferredScale);
    }

    private static float readScale() {
        try {
            float result = Float.parseFloat(System.getProperty("tabbuso.scale", "1.0"));
            return Float.isFinite(result) ? Math.max(0.1f, Math.min(4.0f, result)) : 1.0f;
        } catch (NumberFormatException error) {
            return 1.0f;
        }
    }

    private static Text overrideText(Text original, String property) {
        String value = System.getProperty(property, "");
        return value.isEmpty() ? original : value.equals("null") ? null : Text.literal(value);
    }

    public void invalidate() {
        TabTextureCache.invalidate(this);
        benchmark.interrupt();
        nextRefresh = 0;
        if (connection != null) {
            connection = null;
            entries.clear();
            rows.clear();
            headerLines.clear();
            footerLines.clear();
            lastHeader = null;
            lastFooter = null;
            lastObjective = null;
        }
    }

    public boolean prepare(DrawContext context, int width, Scoreboard scoreboard, ScoreboardObjective objective, Text header, Text footer, TabProfile profile) {
        var network = client.getNetworkHandler();
        if (network == null || width <= 4 || context.getScaledWindowHeight() <= 8) {
            return false;
        }
        if (objective != null && objective.getRenderType() == ScoreboardCriterion.RenderType.HEARTS) {
            if (!fallbackLogged) {
                LOGGER.info("[Tabbuso renderer] vanilla fallback: heart objective not implemented");
                fallbackLogged = true;
            }
            invalidate();
            return false;
        }
        fallbackLogged = false;
        long now = System.nanoTime();
        int height = context.getScaledWindowHeight();
        if (fontEpoch == CachedTabText.epoch() && nextRefresh != 0 && now - nextRefresh < 0 && connection == network && lastObjective == objective && lastHeader == header && lastFooter == footer && screenWidth == width && screenHeight == height) {
            return true;
        }
        fontEpoch = CachedTabText.epoch();
        connection = network;
        lastObjective = objective;
        lastHeader = header;
        lastFooter = footer;
        screenWidth = width;
        screenHeight = height;
        long start = System.nanoTime();
        if (profile != null) profile.collectBegin(start);
        entries.clear();
        entries.addAll(network.getListedPlayerListEntries());
        entries.sort(ordering);
        int available = entries.size();
        int count = Math.min(PlayerBuffer.MAX_PLAYERS, maxPlayers == 0 ? available : Math.min(maxPlayers, available));
        if (entries.size() > count) entries.subList(count, entries.size()).clear();
        if (profile != null) profile.collectEnd(System.nanoTime(), count);
        drawHeads = heads && (client.isInSingleplayer() || network.getConnection().isEncrypted());
        var font = client.textRenderer;
        rows.clear();
        buffer.prepare(count);
        int nameWidth = 0;
        int scoreWidth = 0;
        var format = objective == null ? null : objective.getNumberFormatOr(StyledNumberFormat.YELLOW);
        for (int i = 0; i < count; i++) {
            var entry = entries.get(i);
            var name = CachedTabText.wrap(hud.getPlayerName(entry).asOrderedText());
            int nw = font.getWidth(name);
            boolean spectator = entry.getGameMode() == GameMode.SPECTATOR;
            OrderedText score = null;
            int sw = 0;
            if (objective != null && !spectator) {
                var value = scoreboard.getScore(ScoreHolder.fromProfile(entry.getProfile()), objective);
                score = CachedTabText.wrap(ReadableScoreboardScore.getFormattedScore(value, format).asOrderedText());
                sw = font.getWidth(score);
            }
            nameWidth = Math.max(nameWidth, nw);
            scoreWidth = Math.max(scoreWidth, sw);
            rows.add(new Row(entry, name, nw, score, sw, drawHeads ? entry.getSkinTextures() : null, spectator ? 0x90ffffff : 0xffffffff));
            buffer.set(i, nw, entry.getLatency(), spectator ? 1 : 0, entry.getListOrder());
        }
        int limit = adaptive ? Math.max(1, (maxPlayers == 0 ? available : maxPlayers) / adaptiveDivisor) : maxRows;
        buffer.compute(backend, limit);
        cellWidth = Math.max(16, (drawHeads ? 9 : 0) + nameWidth + (scoreWidth == 0 ? 0 : scoreWidth + 4) + 13);
        gridWidth = buffer.columns() == 0 ? 0 : buffer.columns() * (cellWidth + GAP) - GAP;
        int wrapWidth = Math.max(1, Math.max(gridWidth, (int) ((width - 8) / preferredScale)));
        int hw = makeLines(headerLines, overrideText(header, "tabbuso.header"), wrapWidth);
        int fw = makeLines(footerLines, overrideText(footer, "tabbuso.footer"), wrapWidth);
        contentWidth = Math.max(1, Math.max(gridWidth, Math.max(hw, fw)) + 2);
        gridY = headerLines.isEmpty() ? 0 : headerLines.size() * ROW_HEIGHT + 2;
        footerY = gridY + buffer.rows() * ROW_HEIGHT + (count == 0 ? 0 : 2);
        totalHeight = Math.max(1, footerY + footerLines.size() * ROW_HEIGHT + 2);
        scale = Math.min(preferredScale, Math.min((width - 4f) / contentWidth, (height - 8f) / totalHeight));
        long end = System.nanoTime();
        nextRefresh = end + REFRESH;
        textureGeneration++;
        animatedText = false;
        for (var row : rows) {
            if (hasAnimation(row.name()) || hasAnimation(row.score())) {
                animatedText = true;
                break;
            }
        }
        if (!animatedText) {
            for (var line : headerLines) if (hasAnimation(line.text())) { animatedText = true; break; }
        }
        if (!animatedText) {
            for (var line : footerLines) if (hasAnimation(line.text())) { animatedText = true; break; }
        }
        if (nextLog == 0 || end - nextLog >= 0) {
            LOGGER.info("[Tabbuso renderer] backend={} players={} columns={} rows={} refresh_us={} scale={} buffer_bytes={} heads={} objective={}", backend.name(), count, buffer.columns(), buffer.rows(), (end - start) / 1000, scale, buffer.capacityBytes(), drawHeads, objective != null);
            CachedTabText.report();
            TabTextureCache.report();
            nextLog = end + 5_000_000_000L;
        }
        return true;
    }

    private int makeLines(ArrayList<Line> target, Text text, int maxWidth) {
        target.clear();
        if (text == null) return 0;
        var font = client.textRenderer;
        int largest = 0;
        for (var line : font.wrapLines(text, maxWidth)) {
            int width = font.getWidth(line);
            target.add(new Line(CachedTabText.wrap(line), width));
            largest = Math.max(largest, width);
        }
        return largest;
    }

    private void drawLines(DrawContext context, List<Line> lines, int y) {
        if (lines.isEmpty()) return;
        context.fill(0, y - 1, contentWidth, y + lines.size() * ROW_HEIGHT, 0x80000000);
        for (int i = 0; i < lines.size(); i++) {
            var line = lines.get(i);
            context.drawText(client.textRenderer, line.text(), (contentWidth - line.width()) / 2, y + i * ROW_HEIGHT, 0xffffffff, SHADOW);
        }
    }

    private static boolean hasAnimation(OrderedText text) {
        return text != null && !text.accept((index, style, codePoint) -> !style.isObfuscated());
    }

    public void draw(DrawContext context) {
        var mode = benchmark.begin(System.nanoTime(), rows.size());
        try {
            if (mode == TabRenderBenchmark.Mode.NO_DRAW) return;
            if (!benchmark.isEnabled() && mode == TabRenderBenchmark.Mode.FULL &&
                TabTextureCache.draw(client, context, this, textureGeneration, animatedText, this::drawFull)) return;
            drawRaw(context, mode);
        } finally {
            benchmark.end(System.nanoTime());
        }
    }

    private void drawFull(DrawContext context) {
        drawRaw(context, TabRenderBenchmark.Mode.FULL);
    }

    private void drawRaw(DrawContext context, TabRenderBenchmark.Mode mode) {
        var font = client.textRenderer;
        var matrices = context.getMatrices();
        matrices.pushMatrix();
        try {
            matrices.translate((screenWidth - contentWidth * scale) / 2f, 5f);
            matrices.scale(scale, scale);
            drawLines(context, headerLines, 0);
            int left = (contentWidth - gridWidth) / 2;
            if (!rows.isEmpty()) {
                context.fill(left - 1, gridY - 1, left + gridWidth + 1, gridY + buffer.rows() * ROW_HEIGHT, 0x80000000);
            }
            for (int i = 0; i < rows.size(); i++) {
                int x = left + buffer.column(i) * (cellWidth + GAP);
                int y = gridY + buffer.row(i) * ROW_HEIGHT;
                if (BACKGROUNDS && mode != TabRenderBenchmark.Mode.NO_ROW_BACKGROUNDS) context.fill(x, y, x + cellWidth, y + 8, 0x20ffffff);
            }
            for (int i = 0; i < rows.size(); i++) {
                var row = rows.get(i);
                int x = left + buffer.column(i) * (cellWidth + GAP);
                int y = gridY + buffer.row(i) * ROW_HEIGHT;
                if (row.skin() != null && mode != TabRenderBenchmark.Mode.NO_HEADS) PlayerSkinDrawer.draw(context, row.skin(), x, y, 8);
                if (NAMES && mode != TabRenderBenchmark.Mode.NO_NAMES) context.drawText(font, row.name(), x + (drawHeads ? 9 : 0), y, row.color(), SHADOW && mode != TabRenderBenchmark.Mode.NO_NAME_SHADOW);
                if (row.score() != null && row.scoreWidth() > 0) {
                    context.drawText(font, row.score(), x + cellWidth - 13 - row.scoreWidth(), y, 0xffffffff, SHADOW);
                }
                if (LATENCY && mode != TabRenderBenchmark.Mode.NO_LATENCY) latency.draw(context, cellWidth, x, y, row.entry());
            }
            drawLines(context, footerLines, footerY);
        } finally {
            matrices.popMatrix();
        }
    }
}
