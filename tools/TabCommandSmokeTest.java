import au.magg.tabbuso.TabCommandConfig;
import java.util.List;

public final class TabCommandSmokeTest {
    private static void check(boolean ok) { if (!ok) throw new AssertionError(); }

    public static void main(String[] args) {
        check(TabCommandConfig.SUBCOMMANDS.equals(List.of("config", "backend", "help")));
        check(TabCommandConfig.action("tabbuso") == TabCommandConfig.Action.ROOT);
        check(TabCommandConfig.action("tabbuso config") == TabCommandConfig.Action.CONFIG);
        check(TabCommandConfig.action("tabbuso backend") == TabCommandConfig.Action.BACKEND);
        check(TabCommandConfig.action("tabbuso help") == TabCommandConfig.Action.HELP);
        check(TabCommandConfig.action("tabbuso  config ") == TabCommandConfig.Action.CONFIG);
        check(!TabCommandConfig.matches("tabbusox"));
        for (String old : List.of("scale 1.5", "rows 75", "columns 7", "adaptive 7", "mode rows", "autofit true", "reset", "header test", "footer test", "clear header", "horizontal left", "vertical top", "maxplayers 800", "config extra", "help extra")) {
            String command = "tabbuso " + old;
            check(TabCommandConfig.matches(command));
            try { TabCommandConfig.action(command); throw new AssertionError(command); }
            catch (IllegalArgumentException expected) {}
        }
        System.out.println("Tab command smoke test passed");
    }
}
