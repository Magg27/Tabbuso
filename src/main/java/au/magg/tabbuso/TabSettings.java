package au.magg.tabbuso;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.Properties;

public record TabSettings(float tabGuiScale, int maxCount, Mode layoutMode, int maxRows, int columns,
                          int adaptiveDivisor, String customHeader, String customFooter, boolean autoFit) {
    public enum Mode { ROWS, COLUMNS, ADAPTIVE }
    public static final int MAX_PLAYERS = 65_536;
    private static final String DEFAULT_FILE = "tabGuiScale=0\nmaxCount=0\nlayoutMode=ROWS\nmaxRows=40\ncolumns=5\nadaptiveDivisor=5\ncustomHeader=\ncustomFooter=\nautoFit=true\n";
    public static final TabSettings DEFAULT = new TabSettings(0, 0, Mode.ROWS, 40, 5, 5, "", "", true);

    public static TabSettings parse(Properties p) {
        float scale = Float.parseFloat(p.getProperty("tabGuiScale", "0").trim());
        if (!Float.isFinite(scale) || scale < 0 || scale > 8 || (scale > 0 && scale < 0.1f)) throw new IllegalArgumentException("tabGuiScale must be 0 or 0.1–8");
        String mode = p.getProperty("layoutMode", p.getProperty("adaptive", "false").equalsIgnoreCase("true") ? "ADAPTIVE" : "ROWS");
        String fit = p.getProperty("autoFit", "true").trim();
        if (!fit.equalsIgnoreCase("true") && !fit.equalsIgnoreCase("false")) throw new IllegalArgumentException("autoFit must be true or false");
        return new TabSettings(scale, number(p, "maxCount", 0, 0, MAX_PLAYERS), Mode.valueOf(mode.trim().toUpperCase(Locale.ROOT)),
            number(p, "maxRows", 40, 1, 1000), number(p, "columns", 5, 1, 100), number(p, "adaptiveDivisor", 5, 1, 100),
            p.getProperty("customHeader", ""), p.getProperty("customFooter", ""), Boolean.parseBoolean(fit));
    }

    private static int number(Properties p, String key, int fallback, int min, int max) {
        long value = Long.parseLong(p.getProperty(key, Integer.toString(fallback)).trim());
        if (value < min || value > max) throw new IllegalArgumentException(key + " must be " + min + "–" + max);
        return (int) value;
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
