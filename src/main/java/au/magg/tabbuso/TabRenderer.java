package au.magg.tabbuso;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TabRenderer {
    @FunctionalInterface
    public interface LatencyDrawer {
        void draw(GuiGraphics context, int width, int x, int y, PlayerInfo entry);
    }

    private record Row(PlayerInfo entry, FormattedCharSequence name, int nameWidth, FormattedCharSequence score, int scoreWidth, PlayerSkin skin, int color) {}
    private record Line(FormattedCharSequence text, int width) {}
    private record VisualRow(PlayerInfo entry, TabVisualState.Text name, int nameWidth, TabVisualState.Text score, int scoreWidth, PlayerSkin skin, int color, int latency) {}
    private record GridGeometry(int columns, int rows, int cellWidth, int gridWidth, int left, int gridY, int pingWidth, float originX, float originY, float scale, boolean drawHeads) {}
    private record VisualFrame(GridGeometry geometry, List<VisualRow> players) {}
    private static final boolean CONTENT_CACHE = Boolean.parseBoolean(System.getProperty("tabbuso.contentCache", "true"));
    private final TabVisualState visualState = new TabVisualState();
    private long changedRefreshes, unchangedRefreshes;
    private VisualFrame previousPlanFrame;
    private long plannedFull, plannedPartial, plannedUnchanged, plannedDirty, plannedTotal, plannedRanges;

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
    private final Minecraft client;
    private final PlayerTabOverlay hud;
    private final Comparator<PlayerInfo> ordering;
    private final LatencyDrawer latency;
    private final BetterPingBridge betterPing = BetterPingBridge.create();
    private int pingWidth = 13;
    private float originX, originY;
    private final TabLayout layout = new TabLayout();
    private final AdaptiveLayout adaptive = new AdaptiveLayout();
    private final ArrayList<PlayerInfo> entries = new ArrayList<>();
    private final ArrayList<Row> rows = new ArrayList<>();
    private final ArrayList<Line> headerLines = new ArrayList<>();
    private final ArrayList<Line> footerLines = new ArrayList<>();
    private final boolean heads = Boolean.parseBoolean(System.getProperty("tabbuso.heads", "true"));
    private final TabSettings.Store settingsStore = new TabSettings.Store(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("tabbuso.properties"));
    private TabSettings lastSettings;
    private float lastPreferredScale;
    private ClientPacketListener connection;
    private Objective lastObjective;
    private Component lastHeader;
    private Component lastFooter;
    private long nextRefresh;
    private final TabDecorationClock decorationClock = new TabDecorationClock();
    private int lastAvailable;
    private long decorationUpdates, decorationGeometryChanges;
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

    public TabRenderer(Minecraft client, PlayerTabOverlay hud, Comparator<PlayerInfo> ordering, LatencyDrawer latency) {
        this.client = client;
        this.hud = hud;
        this.ordering = ordering;
        this.latency = latency;
        if (TabProfile.ENABLED) LOGGER.info("[Tabbuso renderer] replacement initialized");
    }

    private static Component overrideText(Component original, String value) {
        return value.isEmpty() ? original : value.equals("null") ? null : Component.literal(value);
    }

    public void invalidate() {
        TabTextureCache.invalidate(this);
        visualState.clear();
        previousPlanFrame = null;
        benchmark.interrupt();
        nextRefresh = 0;
        decorationClock.reset();
        adaptive.reset();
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

    public boolean prepare(GuiGraphics context, int width, Scoreboard scoreboard, Objective objective, Component header, Component footer, TabProfile profile) {
        return prepareWithSettings(context, width, scoreboard, objective, header, footer, profile, settingsStore.current(System.nanoTime()));
    }

    public boolean prepareWithSettings(GuiGraphics context, int width, Scoreboard scoreboard, Objective objective, Component header, Component footer, TabProfile profile, TabSettings settings) {
        var network = client.getConnection();
        if (network == null || width <= 4 || context.guiHeight() <= 8) {
            return false;
        }
        if (objective != null && objective.getRenderType() == ObjectiveCriteria.RenderType.HEARTS) {
            if (!fallbackLogged) {
                LOGGER.info("[Tabbuso renderer] vanilla fallback: heart objective not implemented");
                fallbackLogged = true;
            }
            invalidate();
            return false;
        }
        fallbackLogged = false;
        long now = System.nanoTime();
        int height = context.guiHeight();
        float preferredScale = settings.factor(client.getWindow().getGuiScale());
        boolean settingsChanged = !settings.equals(lastSettings);
        boolean contextChanged = settingsChanged || fontEpoch != CachedTabText.epoch() || connection != network || lastObjective != objective || screenWidth != width || screenHeight != height || lastPreferredScale != preferredScale;
        boolean gridRefresh = contextChanged || nextRefresh == 0 || now - nextRefresh >= 0;
        boolean sampleDecorations = decorationClock.sample(now, contextChanged || nextRefresh == 0);
        if (!sampleDecorations) {
            header = lastHeader;
            footer = lastFooter;
        }
        boolean textChanged = !Objects.equals(lastHeader, header) || !Objects.equals(lastFooter, footer);
        if (!gridRefresh) {
            if (textChanged) {
                var previous = gridGeometry();
                lastHeader = header;
                lastFooter = footer;
                updateLayout(settings, lastAvailable, rows.size(), preferredScale, header, footer, true, now);
                decorationUpdates++;
                if (!previous.equals(gridGeometry())) {
                    decorationGeometryChanges++;
                    var frame = visualFrame();
                    measureDirty(frame, false);
                    if (visualState.changed(frame, false)) textureGeneration++;
                }
            }
            return true;
        }
        if (textChanged) decorationUpdates++;
        if (settingsChanged || fontEpoch != CachedTabText.epoch() || connection != network || screenWidth != width || screenHeight != height || lastPreferredScale != preferredScale) adaptive.reset();
        if (connection != network || fontEpoch != CachedTabText.epoch() || screenWidth != width || screenHeight != height || lastPreferredScale != preferredScale || lastObjective != objective) TabTextureCache.invalidate(this);
        if (settingsChanged) {
            TabTextureCache.invalidate(this);
            nextLog = 0;
            lastSettings = settings;
        }
        fontEpoch = CachedTabText.epoch();
        connection = network;
        lastObjective = objective;
        lastHeader = header;
        lastFooter = footer;
        screenWidth = width;
        screenHeight = height;
        lastPreferredScale = preferredScale;
        long start = TabProfile.ENABLED ? System.nanoTime() : 0L;
        if (profile != null) profile.collectBegin(start);
        entries.clear();
        entries.addAll(network.getListedOnlinePlayers());
        entries.sort(ordering);
        int available = entries.size();
        lastAvailable = available;
        int count = settings.playerCount(available);
        if (entries.size() > count) entries.subList(count, entries.size()).clear();
        if (profile != null) profile.collectEnd(System.nanoTime(), count);
        drawHeads = heads && (client.isLocalServer() || network.getConnection().isEncrypted());
        var font = client.font;
        rows.clear();
        int nameWidth = 0;
        int scoreWidth = 0;
        var format = objective == null ? null : objective.numberFormatOrDefault(StyledFormat.PLAYER_LIST_DEFAULT);
        for (int i = 0; i < count; i++) {
            var entry = entries.get(i);
            var name = CachedTabText.wrap(hud.getNameForDisplay(entry).getVisualOrderText());
            int nw = font.width(name);
            boolean spectator = entry.getGameMode() == GameType.SPECTATOR;
            FormattedCharSequence score = null;
            int sw = 0;
            if (objective != null && !spectator) {
                var value = scoreboard.getPlayerScoreInfo(ScoreHolder.fromGameProfile(entry.getProfile()), objective);
                score = CachedTabText.wrap(ReadOnlyScoreInfo.safeFormatValue(value, format).getVisualOrderText());
                sw = font.width(score);
            }
            nameWidth = Math.max(nameWidth, nw);
            scoreWidth = Math.max(scoreWidth, sw);
            rows.add(new Row(entry, name, nw, score, sw, drawHeads ? entry.getSkin() : null, spectator ? 0x90ffffff : 0xffffffff));
        }
        pingWidth = betterPing.active() ? 58 : 13;
        cellWidth = Math.max(16, (drawHeads ? 9 : 0) + nameWidth + (scoreWidth == 0 ? 0 : scoreWidth + 4) + pingWidth);
        var previousGeometry = gridGeometry();
        updateLayout(settings, available, count, preferredScale, header, footer, textChanged, now);
        if (textChanged && !previousGeometry.equals(gridGeometry())) decorationGeometryChanges++;
        boolean automatic = settings.layoutMode() == TabSettings.Mode.ADAPTIVE;
        animatedText = false;
        for (var row : rows) {
            if (hasAnimation(row.name()) || hasAnimation(row.score())) {
                animatedText = true;
                break;
            }
        }
        boolean force = !CONTENT_CACHE || animatedText || betterPing.active() || benchmark.isEnabled();
        if (force) visualState.clear();
        var frame = !force || TabProfile.ENABLED ? visualFrame() : null;
        measureDirty(frame, force || contextChanged);
        boolean changed = force || visualState.changed(frame, false);
        if (changed) { textureGeneration++; changedRefreshes++; }
        else unchangedRefreshes++;
        long end = System.nanoTime();
        nextRefresh = end + REFRESH;
        if (TabProfile.ENABLED && (nextLog == 0 || end - nextLog >= 0)) {
            LOGGER.info("[Tabbuso renderer] players={} columns={} rows={} refresh_us={} mode={} requested_gui_scale={} preferred_factor={} scale={} effective_gui_scale={} auto_fit={} buffer_bytes={} heads={} objective={} header_lines={} footer_lines={}", count, layout.columns(), layout.rows(), (end - start) / 1000, settings.layoutMode(), settings.tabGuiScale(), preferredScale, scale, scale * client.getWindow().getGuiScale(), (automatic || settings.autoFit()), 0, drawHeads, objective != null, headerLines.size(), footerLines.size());
            CachedTabText.report();
            TabTextureCache.report();
            LOGGER.info("[Tabbuso dirtycache] enabled={} changed={} unchanged={} forced={}", CONTENT_CACHE, changedRefreshes, unchangedRefreshes, force);
            LOGGER.info("[Tabbuso decorations] updates={} geometry_changes={} header_lines={} footer_lines={} max_sample_hz=5", decorationUpdates, decorationGeometryChanges, headerLines.size(), footerLines.size());
            LOGGER.info("[Tabbuso dirtyplan] full={} partial={} unchanged={} dirty_slots={} compared_slots={} ranges={}", plannedFull, plannedPartial, plannedUnchanged, plannedDirty, plannedTotal, plannedRanges);
            plannedFull = plannedPartial = plannedUnchanged = plannedDirty = plannedTotal = plannedRanges = 0;
            decorationUpdates = decorationGeometryChanges = 0;
            changedRefreshes = unchangedRefreshes = 0;
            nextLog = end + 5_000_000_000L;
        }
        return true;
    }

    private void measureDirty(VisualFrame frame, boolean force) {
        if (!TabProfile.ENABLED || frame == null) return;
        var previous = previousPlanFrame;
        var plan = TabDirtyPlan.compare(previous == null ? null : previous.geometry(), previous == null ? List.of() : previous.players(), frame.geometry(), frame.players(), frame.geometry().rows(), force || previous == null);
        previousPlanFrame = frame;
        plannedDirty += plan.changed();
        plannedTotal += plan.total();
        plannedRanges += plan.ranges().size();
        if (plan.full()) plannedFull++;
        else if (plan.changed() == 0) plannedUnchanged++;
        else plannedPartial++;
    }

    private static TabVisualState.Text visualText(FormattedCharSequence sequence) {
        if (sequence == null) return null;
        var builder = new TabVisualState.TextBuilder();
        sequence.accept((index, style, codePoint) -> { builder.append(codePoint, style); return true; });
        return builder.finish();
    }

    private GridGeometry gridGeometry() {
        return new GridGeometry(layout.columns(), layout.rows(), cellWidth, gridWidth, (contentWidth - gridWidth) / 2, gridY, pingWidth, originX, originY, scale, drawHeads);
    }

    private void updateLayout(TabSettings settings, int available, int count, float preferredScale, Component header, Component footer, boolean textChanged, long now) {
        int width = screenWidth, height = screenHeight;
        Component headerText = overrideText(header, settings.customHeader());
        Component footerText = overrideText(footer, settings.customFooter());
        boolean automatic = settings.layoutMode() == TabSettings.Mode.ADAPTIVE;
        AdaptiveLayout.Result fitted = null;
        if (automatic) {
            var input = new AdaptiveLayout.Input(count, cellWidth, width, height, preferredScale);
            fitted = adaptive.select(input, wrap -> measureText(headerText, footerText, wrap), textChanged, now);
            layout.computeColumns(count, fitted.columns());
        } else {
            layout.compute(count, settings.rowLimit(available, count));
        }
        gridWidth = layout.columns() == 0 ? 0 : layout.columns() * (cellWidth + GAP) - GAP;
        int wrapWidth = automatic ? fitted.wrapWidth() : Math.max(1, Math.max(gridWidth, (int) ((width - 8) / preferredScale)));
        int hw = makeLines(headerLines, headerText, wrapWidth);
        int fw = makeLines(footerLines, footerText, wrapWidth);
        contentWidth = Math.max(1, Math.max(gridWidth, Math.max(hw, fw)) + 2);
        gridY = headerLines.isEmpty() ? 0 : headerLines.size() * ROW_HEIGHT + 1;
        footerY = gridY + layout.rows() * ROW_HEIGHT + (count == 0 ? 0 : 1);
        totalHeight = Math.max(1, footerY + footerLines.size() * ROW_HEIGHT + 2);
        float fit = Math.min((width - 4f) / contentWidth, (height - 8f) / totalHeight);
        scale = automatic ? Math.min(fitted.scale(), fit) : settings.autoFit() ? Math.min(preferredScale, fit) : preferredScale;
        originX = settings.originX(width, contentWidth * scale);
        originY = settings.originY(height, totalHeight * scale);
    }

    private VisualFrame visualFrame() {
        var players = new ArrayList<VisualRow>(rows.size());
        for (var row : rows) players.add(new VisualRow(row.entry(), visualText(row.name()), row.nameWidth(), visualText(row.score()), row.scoreWidth(), row.skin(), row.color(), LATENCY ? row.entry().getLatency() : 0));
        return new VisualFrame(gridGeometry(), List.copyOf(players));
    }

    private AdaptiveLayout.Text measureText(Component header, Component footer, int wrapWidth) {
        var font = client.font;
        int maxWidth = 0, h = 0, f = 0;
        if (header != null) {
            var lines = font.split(header, wrapWidth);
            h = lines.size();
            for (var line : lines) maxWidth = Math.max(maxWidth, font.width(line));
        }
        if (footer != null) {
            var lines = font.split(footer, wrapWidth);
            f = lines.size();
            for (var line : lines) maxWidth = Math.max(maxWidth, font.width(line));
        }
        return new AdaptiveLayout.Text(maxWidth, h, f);
    }

    private int makeLines(ArrayList<Line> target, Component text, int maxWidth) {
        target.clear();
        if (text == null) return 0;
        var font = client.font;
        int largest = 0;
        for (var line : font.split(text, maxWidth)) {
            int width = font.width(line);
            target.add(new Line(CachedTabText.wrap(line), width));
            largest = Math.max(largest, width);
        }
        return largest;
    }

    private void drawLines(GuiGraphics context, List<Line> lines, int y) {
        if (lines.isEmpty()) return;
        for (int i = 0; i < lines.size(); i++) {
            var line = lines.get(i);
            context.drawString(client.font, line.text(), (contentWidth - line.width()) / 2, y + i * ROW_HEIGHT, 0xffffffff, SHADOW);
        }
    }

    private static boolean hasAnimation(FormattedCharSequence text) {
        return text != null && !text.accept((index, style, codePoint) -> !style.isObfuscated());
    }

    public void draw(GuiGraphics context) {
        var mode = benchmark.begin(System.nanoTime(), rows.size());
        try {
            if (mode == TabRenderBenchmark.Mode.NO_DRAW) return;
            if (!benchmark.isEnabled() && mode == TabRenderBenchmark.Mode.FULL) {
                drawBackdrop(context);

                float left = originX + ((contentWidth - gridWidth) / 2) * scale;
                float top = originY + gridY * scale;
                boolean cached = !rows.isEmpty() && TabTextureCache.draw(client, context, this, textureGeneration, animatedText, left, top, left + gridWidth * scale, top + layout.rows() * ROW_HEIGHT * scale, scale, !betterPing.active(), this::drawGrid);

                if (!cached) {

                    drawGrid(context);

                }
                drawDecorations(context);
                return;
            }

            drawRaw(context, mode);

        } finally {
            benchmark.end(System.nanoTime());
        }
    }

    public float previewX() { return originX; }
    public float previewY() { return originY; }
    public float previewWidth() { return contentWidth * scale; }
    public float previewHeight() { return totalHeight * scale; }
    public void drawPreview(GuiGraphics context) { drawFull(context); }

    private void drawFull(GuiGraphics context) {
        drawRaw(context, TabRenderBenchmark.Mode.FULL);
    }

    private void drawGrid(GuiGraphics context) {
        drawRaw(context, TabRenderBenchmark.Mode.FULL, false);
    }

    private void drawBackdropLocal(GuiGraphics context) {
        TabBackdrop.draw(contentWidth, gridWidth, gridY, layout.rows(), footerY, headerLines.size(), footerLines.size(), ROW_HEIGHT, context::fill);
    }

    private void drawBackdrop(GuiGraphics context) {
        var matrices = context.pose();
        matrices.pushMatrix();
        try {
            matrices.translate(originX, originY);
            matrices.scale(scale, scale);
            drawBackdropLocal(context);
        } finally {
            matrices.popMatrix();
        }
    }

    private void drawDecorations(GuiGraphics context) {
        if (headerLines.isEmpty() && footerLines.isEmpty()) return;
        var matrices = context.pose();
        matrices.pushMatrix();
        try {
            matrices.translate(originX, originY);
            matrices.scale(scale, scale);
            drawLines(context, headerLines, 0);
            drawLines(context, footerLines, footerY);
        } finally {
            matrices.popMatrix();
        }
    }

    private void drawRaw(GuiGraphics context, TabRenderBenchmark.Mode mode) {
        drawRaw(context, mode, true);
    }

    private void drawRaw(GuiGraphics context, TabRenderBenchmark.Mode mode, boolean decorations) {

        var font = client.font;
        var matrices = context.pose();
        matrices.pushMatrix();
        try {
            matrices.translate(originX, originY);
            matrices.scale(scale, scale);
            if (decorations) {
                drawBackdropLocal(context);
                drawLines(context, headerLines, 0);
            }

            int left = (contentWidth - gridWidth) / 2;
            for (int i = 0; i < rows.size(); i++) {
                int x = left + layout.column(i) * (cellWidth + GAP);
                int y = gridY + layout.row(i) * ROW_HEIGHT;
                if (BACKGROUNDS && mode != TabRenderBenchmark.Mode.NO_ROW_BACKGROUNDS) context.fill(x, y, x + cellWidth, y + 8, 0x20ffffff);
            }

            for (int i = 0; i < rows.size(); i++) {
                var row = rows.get(i);
                int x = left + layout.column(i) * (cellWidth + GAP);
                int y = gridY + layout.row(i) * ROW_HEIGHT;

                if (row.skin() != null && mode != TabRenderBenchmark.Mode.NO_HEADS) PlayerFaceRenderer.draw(context, row.skin(), x, y, 8);

                if (NAMES && mode != TabRenderBenchmark.Mode.NO_NAMES) context.drawString(font, row.name(), x + (drawHeads ? 9 : 0), y, row.color(), SHADOW && mode != TabRenderBenchmark.Mode.NO_NAME_SHADOW);

                if (row.score() != null && row.scoreWidth() > 0) {
                    context.drawString(font, row.score(), x + cellWidth - pingWidth - row.scoreWidth(), y, 0xffffffff, SHADOW);
                }

                if (LATENCY && mode != TabRenderBenchmark.Mode.NO_LATENCY) {
                    if (!betterPing.draw(client, hud, context, cellWidth, x, y, row.entry())) latency.draw(context, cellWidth, x, y, row.entry());
                }

            }
            if (decorations) drawLines(context, footerLines, footerY);
        } finally {
            matrices.popMatrix();

        }
    }
}
