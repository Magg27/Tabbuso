package au.magg.tabbuso.v1_16_1;

import java.util.List;

public final class TabCommandConfig {
    public enum Action { ROOT, CONFIG }
    public static final List<String> SUBCOMMANDS = java.util.Collections.singletonList("config");

    private TabCommandConfig() {}

    public static boolean matches(String command) {
        return command.equals("tabbuso") || (command.startsWith("tabbuso") && command.length() > 7 && Character.isWhitespace(command.charAt(7)));
    }

    public static Action action(String command) {
        if (!matches(command)) throw new IllegalArgumentException("Not a Tabbuso command");
        switch (Java8Collections.strip(command.substring(7))) {
            case "": return Action.ROOT;
            case "config": return Action.CONFIG;
            default: throw new IllegalArgumentException("Unknown command. Use /tabbuso or /tabbuso config");
        }
    }
}
