package au.magg.tabbuso;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

public final class TabCommandConfig {
    private TabCommandConfig() {}

    public static boolean matches(String command) {
        return command.equals("tabbuso") || (command.startsWith("tabbuso") && command.length() > 7 && Character.isWhitespace(command.charAt(7)));
    }

    public static TabSettings read(Path file) throws IOException {
        if (Files.notExists(file)) return TabSettings.DEFAULT;
        var p = new Properties();
        try (var reader = Files.newBufferedReader(file)) { p.load(reader); }
        if (p.isEmpty()) throw new IllegalArgumentException("Empty configuration; use /tabbuso reset to restore defaults");
        return TabSettings.parse(p);
    }

    public static String run(Path file, String command) throws IOException {
        if (!matches(command)) throw new IllegalArgumentException("Not a Tabbuso command");
        String tail = command.substring(7).stripLeading();
        String[] parts = tail.split("\\s+", 2);
        String action = parts[0].toLowerCase(Locale.ROOT);
        String value = parts.length == 2 ? parts[1] : "";
        if (action.isEmpty() || action.equals("help")) {
            return "Commands: /tabbuso config | backend | scale | maxplayers | rows | columns | adaptive | mode | autofit | horizontal | vertical | header | footer | clear | reset\nUse /tabbuso <option> to inspect it, or /tabbuso <option> <value> to change it. Rows, columns and adaptive select their respective layout modes.";
        }
        if (action.equals("reset")) {
            if (!value.isBlank()) throw new IllegalArgumentException("Usage: /tabbuso reset");
            TabConfigFile.save(file, TabConfigFile.values(TabSettings.DEFAULT));
            return "Restored default settings";
        }
        var settings = read(file);
        var p = TabConfigFile.values(settings);
        if (action.equals("config")) {
            if (!value.isBlank()) throw new IllegalArgumentException("Usage: /tabbuso config");
            return "Scale: " + settings.tabGuiScale() + " | Max players: " + settings.maxCount() + " | Layout: " + settings.layoutMode() + "\nRows: " + settings.maxRows() + " | Columns: " + settings.columns() + " | Adaptive divisor: " + settings.adaptiveDivisor() + " | Auto fit: " + settings.autoFit() + "\nHorizontal: " + settings.horizontal() + " | Vertical: " + settings.vertical() + " | Position: " + settings.positionX() + ", " + settings.positionY() + "\nHeader: " + display(settings.customHeader()) + " | Footer: " + display(settings.customFooter());
        }
        if (action.equals("clear")) {
            String key = switch (value.trim().toLowerCase(Locale.ROOT)) {
                case "header" -> "customHeader";
                case "footer" -> "customFooter";
                default -> throw new IllegalArgumentException("Usage: /tabbuso clear header|footer");
            };
            p.setProperty(key, "");
            TabConfigFile.save(file, p);
            return key + " restored to server default";
        }
        String key = switch (action) {
            case "scale" -> "tabGuiScale";
            case "maxplayers" -> "maxCount";
            case "rows" -> "maxRows";
            case "columns" -> "columns";
            case "adaptive" -> "adaptiveDivisor";
            case "mode" -> "layoutMode";
            case "autofit" -> "autoFit";
            case "horizontal" -> "horizontal";
            case "vertical" -> "vertical";
            case "header" -> "customHeader";
            case "footer" -> "customFooter";
            default -> throw new IllegalArgumentException("Unknown option: " + action + ". Use /tabbuso help");
        };
        if (value.isEmpty()) return key + " = " + display(p.getProperty(key));
        p.setProperty(key, value);
        if (action.equals("horizontal")) p.setProperty("positionX", "-1");
        if (action.equals("vertical")) p.setProperty("positionY", "-1");
        switch (action) {
            case "rows" -> p.setProperty("layoutMode", "ROWS");
            case "columns" -> p.setProperty("layoutMode", "COLUMNS");
            case "adaptive" -> p.setProperty("layoutMode", "ADAPTIVE");
        }
        var next = TabSettings.parse(p);
        TabConfigFile.save(file, p);
        return key + " = " + display(TabConfigFile.values(next).getProperty(key)) + " | Layout: " + next.layoutMode();
    }

    private static String display(String value) {
        return value.isEmpty() ? "(server default)" : value;
    }
}
