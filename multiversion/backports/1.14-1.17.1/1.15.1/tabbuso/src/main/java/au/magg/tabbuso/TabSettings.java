package au.magg.tabbuso.v1_15_1;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.Properties;

public final class TabSettings {
    private final float tabGuiScale;
    private final int maxCount;
    private final Mode layoutMode;
    private final int maxRows;
    private final int columns;
    private final String customHeader;
    private final String customFooter;
    private final boolean autoFit;
    private final Horizontal horizontal;
    private final Vertical vertical;
    private final float positionX;
    private final float positionY;
    public TabSettings(float tabGuiScale, int maxCount, Mode layoutMode, int maxRows, int columns, String customHeader, String customFooter, boolean autoFit, Horizontal horizontal, Vertical vertical, float positionX, float positionY) {
        this.tabGuiScale = tabGuiScale;
        this.maxCount = maxCount;
        this.layoutMode = layoutMode;
        this.maxRows = maxRows;
        this.columns = columns;
        this.customHeader = customHeader;
        this.customFooter = customFooter;
        this.autoFit = autoFit;
        this.horizontal = horizontal;
        this.vertical = vertical;
        this.positionX = positionX;
        this.positionY = positionY;
    }
    public float tabGuiScale() { return tabGuiScale; }
    public int maxCount() { return maxCount; }
    public Mode layoutMode() { return layoutMode; }
    public int maxRows() { return maxRows; }
    public int columns() { return columns; }
    public String customHeader() { return customHeader; }
    public String customFooter() { return customFooter; }
    public boolean autoFit() { return autoFit; }
    public Horizontal horizontal() { return horizontal; }
    public Vertical vertical() { return vertical; }
    public float positionX() { return positionX; }
    public float positionY() { return positionY; }
    @Override public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof TabSettings)) return false;
        TabSettings that = (TabSettings)other;
        return Float.compare(tabGuiScale, that.tabGuiScale) == 0 && maxCount == that.maxCount && java.util.Objects.equals(layoutMode, that.layoutMode) && maxRows == that.maxRows && columns == that.columns && java.util.Objects.equals(customHeader, that.customHeader) && java.util.Objects.equals(customFooter, that.customFooter) && autoFit == that.autoFit && java.util.Objects.equals(horizontal, that.horizontal) && java.util.Objects.equals(vertical, that.vertical) && Float.compare(positionX, that.positionX) == 0 && Float.compare(positionY, that.positionY) == 0;
    }
    @Override public int hashCode() {
        int h = 0;
        h = 31 * h + Float.hashCode(tabGuiScale);
        h = 31 * h + Integer.hashCode(maxCount);
        h = 31 * h + java.util.Objects.hashCode(layoutMode);
        h = 31 * h + Integer.hashCode(maxRows);
        h = 31 * h + Integer.hashCode(columns);
        h = 31 * h + java.util.Objects.hashCode(customHeader);
        h = 31 * h + java.util.Objects.hashCode(customFooter);
        h = 31 * h + Boolean.hashCode(autoFit);
        h = 31 * h + java.util.Objects.hashCode(horizontal);
        h = 31 * h + java.util.Objects.hashCode(vertical);
        h = 31 * h + Float.hashCode(positionX);
        h = 31 * h + Float.hashCode(positionY);
        return h;
    }
    @Override public String toString() { return "TabSettings[" + "tabGuiScale=" + tabGuiScale + ", " + "maxCount=" + maxCount + ", " + "layoutMode=" + layoutMode + ", " + "maxRows=" + maxRows + ", " + "columns=" + columns + ", " + "customHeader=" + customHeader + ", " + "customFooter=" + customFooter + ", " + "autoFit=" + autoFit + ", " + "horizontal=" + horizontal + ", " + "vertical=" + vertical + ", " + "positionX=" + positionX + ", " + "positionY=" + positionY + "]"; }

    public enum Mode { ROWS, COLUMNS, ADAPTIVE }
    public enum Horizontal { LEFT, CENTER, RIGHT }
    public enum Vertical { TOP, CENTER, BOTTOM }
    public static final int MAX_PLAYERS = 65_536;
    private static final String DEFAULT_FILE = "tabGuiScale=0\nmaxCount=0\nlayoutMode=ROWS\nmaxRows=40\ncolumns=5\ncustomHeader=\ncustomFooter=\nautoFit=true\nhorizontal=CENTER\nvertical=TOP\npositionX=-1\npositionY=-1\n";
    public static final TabSettings DEFAULT = new TabSettings(0, 0, Mode.ROWS, 40, 5, "", "", true, Horizontal.CENTER, Vertical.TOP, -1, -1);

    public static TabSettings parse(Properties p) {
        float scale = Float.parseFloat(p.getProperty("tabGuiScale", "0").trim());
        if (!Float.isFinite(scale) || scale < 0 || scale > 8 || (scale > 0 && scale < 0.1f)) throw new IllegalArgumentException("tabGuiScale must be 0 or 0.1–8");
        String mode = p.getProperty("layoutMode", p.getProperty("adaptive", "false").equalsIgnoreCase("true") ? "ADAPTIVE" : "ROWS");
        String fit = p.getProperty("autoFit", "true").trim();
        if (!fit.equalsIgnoreCase("true") && !fit.equalsIgnoreCase("false")) throw new IllegalArgumentException("autoFit must be true or false");
        return new TabSettings(scale, number(p, "maxCount", 0, 0, MAX_PLAYERS), Mode.valueOf(mode.trim().toUpperCase(Locale.ROOT)),
            number(p, "maxRows", 40, 1, 1000), number(p, "columns", 5, 1, 100),
            p.getProperty("customHeader", ""), p.getProperty("customFooter", ""), Boolean.parseBoolean(fit),
            Horizontal.valueOf(p.getProperty("horizontal", "CENTER").trim().toUpperCase(Locale.ROOT)),
            Vertical.valueOf(p.getProperty("vertical", "TOP").trim().toUpperCase(Locale.ROOT)), coordinate(p, "positionX"), coordinate(p, "positionY"));
    }

    private static float coordinate(Properties p, String key) {
        float v = Float.parseFloat(p.getProperty(key, "-1").trim());
        if (!Float.isFinite(v) || (v != -1 && (v < 0 || v > 1))) throw new IllegalArgumentException(key + " must be -1 or 0–1");
        return v;
    }

    public static float dragCoordinate(float origin, float available, float margin) {
        return available <= 0 ? 0 : Math.max(0, Math.min(1, (origin - margin) / available));
    }

    private static int number(Properties p, String key, int fallback, int min, int max) {
        long value = Long.parseLong(p.getProperty(key, Integer.toString(fallback)).trim());
        if (value < min || value > max) throw new IllegalArgumentException(key + " must be " + min + "–" + max);
        return (int) value;
    }

    public float originX(int screenWidth, float contentWidth) {
        float space = screenWidth - contentWidth;
        if (positionX >= 0) return 2f + Math.max(0, space - 4f) * positionX;
        switch (horizontal) {
            case LEFT: return 2f;
            case CENTER: return space / 2f;
            case RIGHT: return space - 2f;

            default: throw new AssertionError();
        }
    }

    public float originY(int screenHeight, float contentHeight) {
        float space = screenHeight - contentHeight;
        if (positionY >= 0) return 5f + Math.max(0, space - 8f) * positionY;
        switch (vertical) {
            case TOP: return 5f;
            case CENTER: return Math.max(5f, space / 2f);
            case BOTTOM: return Math.max(5f, space - 3f);

            default: throw new AssertionError();
        }
    }

    public float factor(double globalScale) {
        return tabGuiScale == 0 || !Double.isFinite(globalScale) || globalScale <= 0 ? 1f : (float)(tabGuiScale / globalScale);
    }

    public int playerCount(int available) {
        return Math.min(Math.max(0, available), maxCount == 0 ? MAX_PLAYERS : maxCount);
    }

    public int rowLimit(int available, int count) {
        switch (layoutMode) {
            case ROWS: return maxRows;
            case COLUMNS: return Math.max(1, (count + columns - 1) / columns);
            case ADAPTIVE: throw new IllegalStateException("Adaptive mode requires screen dimensions");

            default: throw new AssertionError();
        }
    }

    public static final class Store {
        private final Path path;
        private TabSettings value = DEFAULT;
        private long lastCheck;
        private boolean checked;
        private String lastError;

        public Store(Path path) {
            this.path = path.toAbsolutePath().normalize();
        }

        public TabSettings current(long now) {
            if (checked && now - lastCheck < 1_000_000_000L) return value;
            boolean first = !checked;
            checked = true;
            lastCheck = now;
            try {
                if (Files.notExists(path)) {
                    Files.createDirectories(path.getParent());
                    try {
                        Files.write(path, DEFAULT_FILE.getBytes(java.nio.charset.StandardCharsets.UTF_8), StandardOpenOption.CREATE_NEW);
                    } catch (java.nio.file.FileAlreadyExistsException ignored) {
                    }
                }
                Properties props = new Properties();
                try (java.io.BufferedReader reader = Files.newBufferedReader(path)) {
                    props.load(reader);
                }
                if (props.isEmpty()) throw new IllegalArgumentException("empty configuration");
                TabSettings next = parse(props);
                if (first || !next.equals(value) || lastError != null) System.out.println("[Tabbuso config] " + path + " " + next);
                value = next;
                lastError = null;
            } catch (IOException | IllegalArgumentException error) {
                String message = error.toString();
                if (!message.equals(lastError)) System.err.println("[Tabbuso config] retaining last valid settings: " + path + " " + message);
                lastError = message;
            }
            return value;
        }
    }
}
