import au.magg.tabbuso.TabSettings;
import au.magg.tabbuso.TabConfigFile;
import au.magg.tabbuso.TabCommandConfig;
import java.nio.file.Files;
import java.util.Properties;

public final class TabPositionSmokeTest {
    private static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    public static void main(String[] args) throws Exception {
        var defaults = TabSettings.parse(new Properties());
        check(defaults.originX(1000, 400) == 300);
        check(defaults.originY(500, 100) == 5);
        var dir = Files.createTempDirectory("tabbuso-position-test");
        var file = dir.resolve("tabbuso.properties");
        try {
            TabCommandConfig.run(file, "tabbuso horizontal right");
            TabCommandConfig.run(file, "tabbuso vertical bottom");
            var s = TabCommandConfig.read(file);
            check(s.originX(1000, 400) == 598);
            check(s.originY(500, 100) == 397);
            check(s.originY(500, 1000) == 5);
            check(TabSettings.parse(TabConfigFile.values(s)).equals(s));
            TabCommandConfig.run(file, "tabbuso horizontal left");
            TabCommandConfig.run(file, "tabbuso vertical center");
            s = TabCommandConfig.read(file);
            check(s.originX(1000, 400) == 2);
            check(s.originY(500, 100) == 200);
            var before = Files.readString(file);
            try {
                TabCommandConfig.run(file, "tabbuso horizontal invalid");
                throw new AssertionError();
            } catch (IllegalArgumentException expected) { check(Files.readString(file).equals(before)); }
            TabCommandConfig.run(file, "tabbuso reset");
            check(TabCommandConfig.read(file).equals(defaults));
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(dir);
        }
        System.out.println("Tab position smoke test passed");
    }
}
