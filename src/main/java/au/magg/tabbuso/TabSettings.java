package au.magg.tabbuso;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.Properties;

public record TabSettings(float tabGuiScale, int maxCount, Mode layoutMode, int maxRows, int columns,
                          int adaptiveDivisor, String customHeader, String customFooter, boolean autoFit, Horizontal horizontal, Vertical vertical, float positionX, float positionY) {
    public enum Mode { ROWS, COLUMNS, ADAPTIVE }
    public enum Horizontal { LEFT, CENTER, RIGHT }
    public enum Vertical { TOP, CENTER, BOTTOM }
    public static final int MAX_PLAYERS = 65_536;
    private static final String DEFAULT_FILE = "tabGuiScale=0\nmaxCount=0\nlayoutMode=ROWS\nmaxRows=40\ncolumns=5\nadaptiveDivisor=5\ncustomHeader=\ncustomFooter=\nautoFit=true\nhorizontal=CENTER\nvertical=TOP\npositionX=-1\npositionY=-1\n";
    public static final TabSettings DEFAULT = new TabSettings(0, 0, Mode.ROWS, 40, 5, 5, "", "", true, Horizontal.CENTER, Vertical.TOP, -1, -1);

    public static TabSettings parse(Properties p) {
        float scale = Float.parseFloat(p.getProperty("tabGuiScale", "0").trim());
        if (!Float.isFinite(scale) || scale < 0 || scale > 8 || (scale > 0 && scale < 0.1f)) throw new IllegalArgumentException("tabGuiScale must be 0 or 0.1–8");
        String mode = p.getProperty("layoutMode", p.getProperty("adaptive", "false").equalsIgnoreCase("true") ? "ADAPTIVE" : "ROWS");
        String fit = p.getProperty("autoFit", "true").trim();
        if (!fit.equalsIgnoreCase("true") && !fit.equalsIgnoreCase("false")) throw new IllegalArgumentException("autoFit must be true or false");
        return new TabSettings(scale, number(p, "maxCount", 0, 0, MAX_PLAYERS), Mode.valueOf(mode.trim().toUpperCase(Locale.ROOT)),
            number(p, "maxRows", 40, 1, 1000), number(p, "columns", 5, 1, 100), number(p, "adaptiveDivisor", 5, 1, 100),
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
        return switch (horizontal) {
            case LEFT -> 2f;
            case CENTER -> space / 2f;
            case RIGHT -> space - 2f;
        };
    }

    public float originY(int screenHeight, float contentHeight) {
        float space = screenHeight - contentHeight;
        if (positionY >= 0) return 5f + Math.max(0, space - 8f) * positionY;
        return switch (vertical) {
            case TOP -> 5f;
            case CENTER -> Math.max(5f, space / 2f);
            case BOTTOM -> Math.max(5f, space - 3f);
        };
    }

    public float factor(double globalScale) {
        return tabGuiScale == 0 || !Double.isFinite(globalScale) || globalScale <= 0 ? 1f : (float)(tabGuiScale / globalScale);
    }

    public int playerCount(int available) {
        return Math.min(Math.max(0, available), maxCount == 0 ? MAX_PLAYERS : maxCount);
    }

    public int rowLimit(int available, int count) {
        return switch (layoutMode) {
            case ROWS -> maxRows;
            case COLUMNS -> Math.max(1, (count + columns - 1) / columns);
            case ADAPTIVE -> Math.max(1, (maxCount == 0 ? available : maxCount) / adaptiveDivisor);
        };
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
                        Files.writeString(path, DEFAULT_FILE, StandardOpenOption.CREATE_NEW);
                    } catch (java.nio.file.FileAlreadyExistsException ignored) {
                    }
                }
                Properties props = new Properties();
                try (var reader = Files.newBufferedReader(path)) {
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
