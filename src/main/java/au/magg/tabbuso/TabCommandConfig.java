package au.magg.tabbuso;

import java.util.List;

public final class TabCommandConfig {
    public enum Action { ROOT, CONFIG, BACKEND, HELP }
    public static final List<String> SUBCOMMANDS = List.of("config", "backend", "help");

    private TabCommandConfig() {}

    public static boolean matches(String command) {
        return command.equals("tabbuso") || (command.startsWith("tabbuso") && command.length() > 7 && Character.isWhitespace(command.charAt(7)));
    }

    public static Action action(String command) {
        if (!matches(command)) throw new IllegalArgumentException("Not a Tabbuso command");
        return switch (command.substring(7).strip()) {
            case "" -> Action.ROOT;
            case "config" -> Action.CONFIG;
            case "backend" -> Action.BACKEND;
            case "help" -> Action.HELP;
            default -> throw new IllegalArgumentException("Unknown command. Use /tabbuso help");
        };
    }
}
