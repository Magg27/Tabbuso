import au.magg.tabbuso.TabCommandConfig;
import au.magg.tabbuso.TabSettings;
import java.nio.file.Files;

public final class TabCommandSmokeTest {
    private static void check(boolean value) {
        if (!value) throw new AssertionError();
    }

    public static void main(String[] args) throws Exception {
        var dir = Files.createTempDirectory("tabbuso-command-");
        var file = dir.resolve("tabbuso.properties");
        try {
            check(TabCommandConfig.matches("tabbuso") && TabCommandConfig.matches("tabbuso rows 75"));
            check(!TabCommandConfig.matches("tabbusox") && !TabCommandConfig.matches("help tabbuso"));
            TabCommandConfig.run(file, "tabbuso help");
            check(!Files.exists(file));
            for (String command : new String[]{"scale 1.5", "maxplayers 800", "rows 75", "adaptive 7", "columns 5", "mode rows", "autofit false", "header a=b: 世界 test", "footer null"}) {
                TabCommandConfig.run(file, "tabbuso " + command);
            }
            var s = TabCommandConfig.read(file);
            check(s.tabGuiScale() == 1.5f && s.maxCount() == 800 && s.maxRows() == 75 && s.columns() == 5 && s.adaptiveDivisor() == 7);
            check(s.layoutMode() == TabSettings.Mode.ROWS && !s.autoFit());
            check(s.customHeader().equals("a=b: 世界 test") && s.customFooter().equals("null"));
            TabCommandConfig.run(file, "tabbuso columns 4");
            check(TabCommandConfig.read(file).layoutMode() == TabSettings.Mode.COLUMNS);
            TabCommandConfig.run(file, "tabbuso adaptive 7");
            check(TabCommandConfig.read(file).layoutMode() == TabSettings.Mode.ADAPTIVE);
            TabCommandConfig.run(file, "tabbuso clear header");
            check(TabCommandConfig.read(file).customHeader().isEmpty());
            var bytes = Files.readString(file);
            for (String invalid : new String[]{"scale NaN", "rows 0", "maxplayers 65537", "columns 101", "adaptive 0", "autofit maybe", "mode unknown", "clear all", "reset extra"}) {
                try {
                    TabCommandConfig.run(file, "tabbuso " + invalid);
                    throw new AssertionError("Accepted " + invalid);
                } catch (IllegalArgumentException expected) {
                    check(Files.readString(file).equals(bytes));
                }
            }
            TabCommandConfig.run(file, "tabbuso config");
            check(Files.readString(file).equals(bytes));
            Files.writeString(file, "maxCount=-1\n");
            try {
                TabCommandConfig.run(file, "tabbuso rows 75");
                throw new AssertionError("Corrupt config replaced");
            } catch (IllegalArgumentException expected) {
                check(Files.readString(file).equals("maxCount=-1\n"));
            }
            TabCommandConfig.run(file, "tabbuso reset");
            check(TabCommandConfig.read(file).equals(TabSettings.DEFAULT));
            System.out.println("Tab command smoke test passed");
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(dir);
        }
    }
}
