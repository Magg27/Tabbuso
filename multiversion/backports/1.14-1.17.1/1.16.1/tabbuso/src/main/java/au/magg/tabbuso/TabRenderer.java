package au.magg.tabbuso.v1_16_1;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import au.magg.tabbuso.v1_16_1.LegacyGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

public final class TabRenderer {
    @FunctionalInterface
    public interface LatencyDrawer {
        void draw(LegacyGraphics context, int width, int x, int y, PlayerInfo entry);
    }

    private static final class Row {
        private final PlayerInfo entry;
        private final FormattedText name;
        private final int nameWidth;
        private final FormattedText score;
        private final int scoreWidth;
        private final ResourceLocation skin;
        private final int color;
        private final TabPreparedText<FormattedText> preparedName;
        private final TabPreparedText<FormattedText> preparedScore;
        public Row(PlayerInfo entry, FormattedText name, int nameWidth, FormattedText score, int scoreWidth, ResourceLocation skin, int color, TabPreparedText<FormattedText> preparedName, TabPreparedText<FormattedText> preparedScore) { this.entry = entry; this.name = name; this.nameWidth = nameWidth; this.score = score; this.scoreWidth = scoreWidth; this.skin = skin; this.color = color; this.preparedName = preparedName; this.preparedScore = preparedScore; }
        public PlayerInfo entry() { return entry; }
        public FormattedText name() { return name; }
        public int nameWidth() { return nameWidth; }
        public FormattedText score() { return score; }
        public int scoreWidth() { return scoreWidth; }
        public ResourceLocation skin() { return skin; }
        public int color() { return color; }
        public TabPreparedText<FormattedText> preparedName() { return preparedName; }
        public TabPreparedText<FormattedText> preparedScore() { return preparedScore; }
        @Override public boolean equals(Object other) { if (this == other) return true; if (!(other instanceof Row)) return false; Row that = (Row)other; return java.util.Objects.equals(entry, that.entry) && java.util.Objects.equals(name, that.name) && nameWidth == that.nameWidth && java.util.Objects.equals(score, that.score) && scoreWidth == that.scoreWidth && java.util.Objects.equals(skin, that.skin) && color == that.color && java.util.Objects.equals(preparedName, that.preparedName) && java.util.Objects.equals(preparedScore, that.preparedScore); }
        @Override public int hashCode() { return java.util.Objects.hash(entry, name, nameWidth, score, scoreWidth, skin, color, preparedName, preparedScore); }
        @Override public String toString() { return "Row[" + "entry=" + entry + ", " + "name=" + name + ", " + "nameWidth=" + nameWidth + ", " + "score=" + score + ", " + "scoreWidth=" + scoreWidth + ", " + "skin=" + skin + ", " + "color=" + color + ", " + "preparedName=" + preparedName + ", " + "preparedScore=" + preparedScore + "]"; }
}
    private static final class Line {
        private final FormattedText text;
        private final int width;
        public Line(FormattedText text, int width) { this.text = text; this.width = width; }
        public FormattedText text() { return text; }
        public int width() { return width; }
        @Override public boolean equals(Object other) { if (this == other) return true; if (!(other instanceof Line)) return false; Line that = (Line)other; return java.util.Objects.equals(text, that.text) && width == that.width; }
        @Override public int hashCode() { return java.util.Objects.hash(text, width); }
        @Override public String toString() { return "Line[" + "text=" + text + ", " + "width=" + width + "]"; }
}
    private static final class VisualRow {
        private final PlayerInfo entry;
        private final TabVisualState.Text name;
        private final int nameWidth;
        private final TabVisualState.Text score;
        private final int scoreWidth;
        private final ResourceLocation skin;
        private final int color;
        private final int latency;
        public VisualRow(PlayerInfo entry, TabVisualState.Text name, int nameWidth, TabVisualState.Text score, int scoreWidth, ResourceLocation skin, int color, int latency) { this.entry = entry; this.name = name; this.nameWidth = nameWidth; this.score = score; this.scoreWidth = scoreWidth; this.skin = skin; this.color = color; this.latency = latency; }
        public PlayerInfo entry() { return entry; }
        public TabVisualState.Text name() { return name; }
        public int nameWidth() { return nameWidth; }
        public TabVisualState.Text score() { return score; }
        public int scoreWidth() { return scoreWidth; }
        public ResourceLocation skin() { return skin; }
        public int color() { return color; }
        public int latency() { return latency; }
        @Override public boolean equals(Object other) { if (this == other) return true; if (!(other instanceof VisualRow)) return false; VisualRow that = (VisualRow)other; return java.util.Objects.equals(entry, that.entry) && java.util.Objects.equals(name, that.name) && nameWidth == that.nameWidth && java.util.Objects.equals(score, that.score) && scoreWidth == that.scoreWidth && java.util.Objects.equals(skin, that.skin) && color == that.color && latency == that.latency; }
        @Override public int hashCode() { return java.util.Objects.hash(entry, name, nameWidth, score, scoreWidth, skin, color, latency); }
        @Override public String toString() { return "VisualRow[" + "entry=" + entry + ", " + "name=" + name + ", " + "nameWidth=" + nameWidth + ", " + "score=" + score + ", " + "scoreWidth=" + scoreWidth + ", " + "skin=" + skin + ", " + "color=" + color + ", " + "latency=" + latency + "]"; }
}
    private static final class GridGeometry {
        private final int columns;
        private final int rows;
        private final int cellWidth;
        private final int gridWidth;
        private final int left;
        private final int gridY;
        private final int pingWidth;
        private final float originX;
        private final float originY;
        private final float scale;
        private final boolean drawHeads;
        public GridGeometry(int columns, int rows, int cellWidth, int gridWidth, int left, int gridY, int pingWidth, float originX, float originY, float scale, boolean drawHeads) { this.columns = columns; this.rows = rows; this.cellWidth = cellWidth; this.gridWidth = gridWidth; this.left = left; this.gridY = gridY; this.pingWidth = pingWidth; this.originX = originX; this.originY = originY; this.scale = scale; this.drawHeads = drawHeads; }
        public int columns() { return columns; }
        public int rows() { return rows; }
        public int cellWidth() { return cellWidth; }
        public int gridWidth() { return gridWidth; }
        public int left() { return left; }
        public int gridY() { return gridY; }
        public int pingWidth() { return pingWidth; }
        public float originX() { return originX; }
        public float originY() { return originY; }
        public float scale() { return scale; }
        public boolean drawHeads() { return drawHeads; }
        @Override public boolean equals(Object other) { if (this == other) return true; if (!(other instanceof GridGeometry)) return false; GridGeometry that = (GridGeometry)other; return columns == that.columns && rows == that.rows && cellWidth == that.cellWidth && gridWidth == that.gridWidth && left == that.left && gridY == that.gridY && pingWidth == that.pingWidth && Float.compare(originX, that.originX) == 0 && Float.compare(originY, that.originY) == 0 && Float.compare(scale, that.scale) == 0 && drawHeads == that.drawHeads; }
        @Override public int hashCode() { return java.util.Objects.hash(columns, rows, cellWidth, gridWidth, left, gridY, pingWidth, originX, originY, scale, drawHeads); }
        @Override public String toString() { return "GridGeometry[" + "columns=" + columns + ", " + "rows=" + rows + ", " + "cellWidth=" + cellWidth + ", " + "gridWidth=" + gridWidth + ", " + "left=" + left + ", " + "gridY=" + gridY + ", " + "pingWidth=" + pingWidth + ", " + "originX=" + originX + ", " + "originY=" + originY + ", " + "scale=" + scale + ", " + "drawHeads=" + drawHeads + "]"; }
}
    private static final class VisualFrame {
        private final GridGeometry geometry;
        private final List<VisualRow> players;
        public VisualFrame(GridGeometry geometry, List<VisualRow> players) { this.geometry = geometry; this.players = players; }
        public GridGeometry geometry() { return geometry; }
        public List<VisualRow> players() { return players; }
        @Override public boolean equals(Object other) { if (this == other) return true; if (!(other instanceof VisualFrame)) return false; VisualFrame that = (VisualFrame)other; return java.util.Objects.equals(geometry, that.geometry) && java.util.Objects.equals(players, that.players); }
        @Override public int hashCode() { return java.util.Objects.hash(geometry, players); }
        @Override public String toString() { return "VisualFrame[" + "geometry=" + geometry + ", " + "players=" + players + "]"; }
}
    private static final boolean CONTENT_CACHE = Boolean.parseBoolean(System.getProperty("tabbuso.contentCache", "true"));
    private final TabVisualState visualState = new TabVisualState();
    private long changedRefreshes, unchangedRefreshes;
    private VisualFrame previousPlanFrame;
    private long plannedFull, plannedPartial, plannedUnchanged, plannedDirty, plannedTotal, plannedRanges;

    private static final Logger LOGGER = LogManager.getLogger("Tabbuso");
    private static final long REFRESH = 250_000_000L;
    private static final int ROW_HEIGHT = 9;
    private static final int GAP = 5;
    private static final boolean NAMES = Boolean.parseBoolean(System.getProperty("tabbuso.names", "true"));
    private static final boolean SHADOW = Boolean.parseBoolean(System.getProperty("tabbuso.shadow", "true"));
    private static final boolean BACKGROUNDS = Boolean.parseBoolean(System.getProperty("tabbuso.backgrounds", "true"));
    private static final boolean LATENCY = Boolean.parseBoolean(System.getProperty("tabbuso.latency", "true"));
    private static final boolean RETAIN = Boolean.parseBoolean(System.getProperty("tabbuso.retainCache", "true"));
    private static final boolean REUSE_TEXT = Boolean.parseBoolean(System.getProperty("tabbuso.reuseText", "true"));
    private final TabOpenState openState = new TabOpenState();
    private net.minecraft.client.gui.Font lastFont;
    private long openingStart, openingPrepared, textReuses, textBuilds;
    private boolean opening;
    private long fontEpoch = -1;
    private long textureGeneration;
    private boolean animatedText;
    private final TabRenderBenchmark benchmark = new TabRenderBenchmark(
        Boolean.getBoolean("tabbuso.benchmark") || java.nio.file.Files.isRegularFile(java.nio.file.Paths.get("config", "tabbuso-benchmark.flag")),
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
        return value.isEmpty() ? original : value.equals("null") ? null : new net.minecraft.network.chat.TextComponent(value);
    }

    public void hidden() {
        if (!openState.hide()) return;
        if (!RETAIN) {
            invalidate();
            return;
        }
        benchmark.interrupt();
        opening = false;
        nextRefresh = 0;
    }

    public void invalidate() {
        openState.reset();
        opening = false;
        lastFont = null;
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

    public boolean prepare(LegacyGraphics context, int width, Scoreboard scoreboard, Objective objective, Component header, Component footer, TabProfile profile) {
        return prepareWithSettings(context, width, scoreboard, objective, header, footer, profile, settingsStore.current(System.nanoTime()));
    }

    public boolean prepareWithSettings(LegacyGraphics context, int width, Scoreboard scoreboard, Objective objective, Component header, Component footer, TabProfile profile, TabSettings settings) {
        ClientPacketListener network = client.getConnection();
        if (network == null || width <= 4 || context.guiHeight() <= 8) {
            invalidate();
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
        opening = openState.open();
        if (opening && TabProfile.ENABLED) openingStart = now;
        int height = context.guiHeight();
        float preferredScale = settings.factor(client.getWindow().getGuiScale());
        boolean settingsChanged = !settings.equals(lastSettings);
        boolean fontChanged = fontEpoch != CachedTabText.epoch() || lastFont != client.font;
        boolean contextChanged = settingsChanged || fontChanged || connection != network || lastObjective != objective || screenWidth != width || screenHeight != height || lastPreferredScale != preferredScale;
        boolean gridRefresh = contextChanged || nextRefresh == 0 || now - nextRefresh >= 0;
        boolean sampleDecorations = decorationClock.sample(now, contextChanged || nextRefresh == 0);
        if (!sampleDecorations) {
            header = lastHeader;
            footer = lastFooter;
        }
        boolean textChanged = !Objects.equals(lastHeader, header) || !Objects.equals(lastFooter, footer);
        if (!gridRefresh) {
            if (textChanged) {
                GridGeometry previous = gridGeometry();
                lastHeader = header;
                lastFooter = footer;
                updateLayout(settings, lastAvailable, rows.size(), preferredScale, header, footer, true, now);
                decorationUpdates++;
                if (!previous.equals(gridGeometry())) {
                    decorationGeometryChanges++;
                    VisualFrame frame = visualFrame();
                    measureDirty(frame, false);
                    if (visualState.changed(frame, false)) textureGeneration++;
                }
            }
            return true;
        }
        if (textChanged) decorationUpdates++;
        if (settingsChanged || fontChanged || connection != network || screenWidth != width || screenHeight != height || lastPreferredScale != preferredScale) adaptive.reset();
        if (connection != network || fontChanged || screenWidth != width || screenHeight != height || lastPreferredScale != preferredScale || lastObjective != objective) TabTextureCache.invalidate(this);
        if (settingsChanged) {
            TabTextureCache.invalidate(this);
            nextLog = 0;
            lastSettings = settings;
        }
        IdentityHashMap<PlayerInfo, Row> previousRows = new IdentityHashMap<PlayerInfo, Row>();
        if (REUSE_TEXT && !fontChanged && connection == network) {
            for (Row row : rows) previousRows.put(row.entry(), row);
        }
        fontEpoch = CachedTabText.epoch();
        lastFont = client.font;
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
        entries.addAll(network.getOnlinePlayers());
        entries.sort(ordering);
        int available = entries.size();
        lastAvailable = available;
        int count = settings.playerCount(available);
        if (entries.size() > count) entries.subList(count, entries.size()).clear();
        if (profile != null) profile.collectEnd(System.nanoTime(), count);
        drawHeads = heads && (client.isLocalServer() || network.getConnection().isEncrypted());
        rows.clear();
        int nameWidth = 0;
        int scoreWidth = 0;
        for (int i = 0; i < count; i++) {
            PlayerInfo entry = entries.get(i);
            Row old = previousRows.get(entry);
            TabPreparedText<FormattedText> name = prepareText(hud.getNameForDisplay(entry), old == null ? null : old.preparedName());
            boolean spectator = entry.getGameMode() == GameType.SPECTATOR;
            TabPreparedText<FormattedText> score = null;
            if (objective != null && !spectator) {
                int value = scoreboard.hasPlayerScore(entry.getProfile().getName(), objective) ? scoreboard.getOrCreatePlayerScore(entry.getProfile().getName(), objective).getScore() : 0;
                score = prepareText(new net.minecraft.network.chat.TextComponent(Integer.toString(value)), old == null ? null : old.preparedScore());
            }
            int nw = name.width(), sw = score == null ? 0 : score.width();
            nameWidth = Math.max(nameWidth, nw);
            scoreWidth = Math.max(scoreWidth, sw);
            rows.add(new Row(entry, name.value(), nw, score == null ? null : score.value(), sw, drawHeads ? entry.getSkinLocation() : null, spectator ? 0x90ffffff : 0xffffffff, name, score));
        }
        pingWidth = betterPing.active() ? 58 : 13;
        cellWidth = Math.max(16, (drawHeads ? 9 : 0) + nameWidth + (scoreWidth == 0 ? 0 : scoreWidth + 4) + pingWidth);
        GridGeometry previousGeometry = gridGeometry();
        updateLayout(settings, available, count, preferredScale, header, footer, textChanged, now);
        if (textChanged && !previousGeometry.equals(gridGeometry())) decorationGeometryChanges++;
        boolean automatic = settings.layoutMode() == TabSettings.Mode.ADAPTIVE;
        animatedText = false;
        for (Row row : rows) {
            if (hasAnimation(row.name()) || hasAnimation(row.score())) {
                animatedText = true;
                break;
            }
        }
        boolean force = !CONTENT_CACHE || animatedText || betterPing.active() || benchmark.isEnabled();
        if (force) visualState.clear();
        VisualFrame frame = !force || TabProfile.ENABLED ? visualFrame() : null;
        measureDirty(frame, force || contextChanged);
        boolean changed = force || visualState.changed(frame, false);
        if (changed) { textureGeneration++; changedRefreshes++; }
        else unchangedRefreshes++;
        long end = System.nanoTime();
        if (opening && TabProfile.ENABLED) openingPrepared = end;
        if (TabProfile.ENABLED && (opening || end - start > 4_000_000L)) {
            LOGGER.info("[Tabbuso refresh] opening={} players={} changed={} prepare_us={}", opening, count, changed, (end - start) / 1000);
        }
        nextRefresh = end + REFRESH;
        if (TabProfile.ENABLED && (nextLog == 0 || end - nextLog >= 0)) {
            LOGGER.info("[Tabbuso renderer] players={} columns={} rows={} refresh_us={} mode={} requested_gui_scale={} preferred_factor={} scale={} effective_gui_scale={} auto_fit={} buffer_bytes={} heads={} objective={} header_lines={} footer_lines={}", count, layout.columns(), layout.rows(), (end - start) / 1000, settings.layoutMode(), settings.tabGuiScale(), preferredScale, scale, scale * client.getWindow().getGuiScale(), (automatic || settings.autoFit()), 0, drawHeads, objective != null, headerLines.size(), footerLines.size());
            LOGGER.info("[Tabbuso prepared] enabled={} reused={} built={}", REUSE_TEXT, textReuses, textBuilds);
            textReuses = textBuilds = 0;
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
        VisualFrame previous = previousPlanFrame;
        TabDirtyPlan.Plan plan = TabDirtyPlan.compare(previous == null ? null : previous.geometry(), previous == null ? java.util.Collections.emptyList() : previous.players(), frame.geometry(), frame.players(), frame.geometry().rows(), force || previous == null);
        previousPlanFrame = frame;
        plannedDirty += plan.changed();
        plannedTotal += plan.total();
        plannedRanges += plan.ranges().size();
        if (plan.full()) plannedFull++;
        else if (plan.changed() == 0) plannedUnchanged++;
        else plannedPartial++;
    }

    private TabPreparedText<FormattedText> prepareText(FormattedText raw, TabPreparedText<FormattedText> previous) {
        TabVisualState.Text key = visualText(raw);
        boolean reusable = REUSE_TEXT && !hasAnimation(raw);
        TabPreparedText<FormattedText> value = TabPreparedText.select(previous, key, reusable, () -> CachedTabText.wrap(raw), client.font::width);
        if (TabProfile.ENABLED) {
            if (value == previous) textReuses++;
            else textBuilds++;
        }
        return value;
    }

    private static TabVisualState.Text visualText(FormattedText sequence) {
        if (sequence == null) return null;
        TabVisualState.TextBuilder builder = new TabVisualState.TextBuilder();
        sequence.visit((style, segment) -> {
            segment.codePoints().forEach(codePoint -> builder.append(codePoint, style));
            return java.util.Optional.empty();
        }, net.minecraft.network.chat.Style.EMPTY);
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
            AdaptiveLayout.Input input = new AdaptiveLayout.Input(count, cellWidth, width, height, preferredScale);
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
        ArrayList<VisualRow> players = new ArrayList<VisualRow>(rows.size());
        for (Row row : rows) players.add(new VisualRow(row.entry(), row.preparedName().key(), row.nameWidth(), row.preparedScore() == null ? null : row.preparedScore().key(), row.scoreWidth(), row.skin(), row.color(), LATENCY ? row.entry().getLatency() : 0));
        return new VisualFrame(gridGeometry(), Java8Collections.copyOf(players));
    }

    private AdaptiveLayout.Text measureText(Component header, Component footer, int wrapWidth) {
        net.minecraft.client.gui.Font font = client.font;
        int maxWidth = 0, h = 0, f = 0;
        if (header != null) {
            List<FormattedText> lines = font.split(header, wrapWidth);
            h = lines.size();
            for (FormattedText line : lines) maxWidth = Math.max(maxWidth, font.width(line));
        }
        if (footer != null) {
            List<FormattedText> lines = font.split(footer, wrapWidth);
            f = lines.size();
            for (FormattedText line : lines) maxWidth = Math.max(maxWidth, font.width(line));
        }
        return new AdaptiveLayout.Text(maxWidth, h, f);
    }

    private int makeLines(ArrayList<Line> target, Component text, int maxWidth) {
        target.clear();
        if (text == null) return 0;
        net.minecraft.client.gui.Font font = client.font;
        int largest = 0;
        for (FormattedText line : font.split(text, maxWidth)) {
            int width = font.width(line);
            target.add(new Line(CachedTabText.wrap(line), width));
            largest = Math.max(largest, width);
        }
        return largest;
    }

    private void drawLines(LegacyGraphics context, List<Line> lines, int y) {
        if (lines.isEmpty()) return;
        for (int i = 0; i < lines.size(); i++) {
            Line line = lines.get(i);
            context.drawString(client.font, line.text(), (contentWidth - line.width()) / 2, y + i * ROW_HEIGHT, 0xffffffff, SHADOW);
        }
    }

    private static boolean hasAnimation(FormattedText text) {
        return text != null && text.visit((style, segment) -> {
            if (style.isObfuscated()) return java.util.Optional.of(Boolean.TRUE);
            for (int i = 0; i + 1 < segment.length(); i++) {
                if (segment.charAt(i) == '\u00a7' && Character.toLowerCase(segment.charAt(i + 1)) == 'k') return java.util.Optional.of(Boolean.TRUE);
            }
            return java.util.Optional.<Boolean>empty();
        }, net.minecraft.network.chat.Style.EMPTY).isPresent();
    }

    public void draw(LegacyGraphics context) {
        TabRenderBenchmark.Mode mode = benchmark.begin(System.nanoTime(), rows.size());
        boolean cached = false;
        try {
            if (mode == TabRenderBenchmark.Mode.NO_DRAW) return;
            if (!benchmark.isEnabled() && mode == TabRenderBenchmark.Mode.FULL) {
                drawBackdrop(context);

                float left = originX + ((contentWidth - gridWidth) / 2) * scale;
                float top = originY + gridY * scale;
                cached = !rows.isEmpty() && TabTextureCache.draw(client, context, this, textureGeneration, animatedText, opening, left, top, left + gridWidth * scale, top + layout.rows() * ROW_HEIGHT * scale, scale, !betterPing.active(), this::drawGrid);

                if (!cached) {

                    drawGrid(context);

                }
                drawDecorations(context);
                return;
            }

            drawRaw(context, mode);

        } finally {
            long end = System.nanoTime();
            if (opening && TabProfile.ENABLED) LOGGER.info("[Tabbuso opening] players={} prepare_us={} submit_us={} total_cpu_us={} texture_presented={}", rows.size(), (openingPrepared - openingStart) / 1000, (end - openingPrepared) / 1000, (end - openingStart) / 1000, cached);
            opening = false;
            benchmark.end(end);
        }
    }

    public float previewX() { return originX; }
    public float previewY() { return originY; }
    public float previewWidth() { return contentWidth * scale; }
    public float previewHeight() { return totalHeight * scale; }
    public void drawPreview(LegacyGraphics context) { drawFull(context); }

    private void drawFull(LegacyGraphics context) {
        drawRaw(context, TabRenderBenchmark.Mode.FULL);
    }

    private void drawGrid(LegacyGraphics context) {
        drawRaw(context, TabRenderBenchmark.Mode.FULL, false);
    }

    private void drawBackdropLocal(LegacyGraphics context) {
        TabBackdrop.draw(contentWidth, gridWidth, gridY, layout.rows(), footerY, headerLines.size(), footerLines.size(), ROW_HEIGHT, context::fill);
    }

    private void drawBackdrop(LegacyGraphics context) {
        com.mojang.blaze3d.vertex.PoseStack matrices = context.pose();
        matrices.pushPose();
        try {
            matrices.translate(originX, originY,0f);
            matrices.scale(scale, scale,1f);
            drawBackdropLocal(context);
        } finally {
            matrices.popPose();
        }
    }

    private void drawDecorations(LegacyGraphics context) {
        if (headerLines.isEmpty() && footerLines.isEmpty()) return;
        com.mojang.blaze3d.vertex.PoseStack matrices = context.pose();
        matrices.pushPose();
        try {
            matrices.translate(originX, originY,0f);
            matrices.scale(scale, scale,1f);
            drawLines(context, headerLines, 0);
            drawLines(context, footerLines, footerY);
        } finally {
            matrices.popPose();
        }
    }

    private void drawRaw(LegacyGraphics context, TabRenderBenchmark.Mode mode) {
        drawRaw(context, mode, true);
    }

    private void drawRaw(LegacyGraphics context, TabRenderBenchmark.Mode mode, boolean decorations) {

        net.minecraft.client.gui.Font font = client.font;
        com.mojang.blaze3d.vertex.PoseStack matrices = context.pose();
        matrices.pushPose();
        try {
            matrices.translate(originX, originY,0f);
            matrices.scale(scale, scale,1f);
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
                Row row = rows.get(i);
                int x = left + layout.column(i) * (cellWidth + GAP);
                int y = gridY + layout.row(i) * ROW_HEIGHT;

                if (row.skin() != null && mode != TabRenderBenchmark.Mode.NO_HEADS) context.face(row.skin(), x, y);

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
            matrices.popPose();

        }
    }
}
