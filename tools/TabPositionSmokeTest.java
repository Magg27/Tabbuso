import au.magg.tabbuso.TabSettings;
import au.magg.tabbuso.TabConfigFile;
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
            var p = TabConfigFile.values(defaults);
            p.setProperty("horizontal", "RIGHT");
            p.setProperty("vertical", "BOTTOM");
            TabConfigFile.save(file, p);
            var s = new TabSettings.Store(file).current(System.nanoTime());
            check(s.originX(1000, 400) == 598);
            check(s.originY(500, 100) == 397);
            check(s.originY(500, 1000) == 5);
            check(TabSettings.parse(TabConfigFile.values(s)).equals(s));
            p.setProperty("horizontal", "LEFT");
            p.setProperty("vertical", "CENTER");
            TabConfigFile.save(file, p);
            s = new TabSettings.Store(file).current(System.nanoTime());
            check(s.originX(1000, 400) == 2);
            check(s.originY(500, 100) == 200);
            var before = Files.readString(file);
            p.setProperty("horizontal", "invalid");
            try { TabConfigFile.save(file, p); throw new AssertionError(); }
            catch (IllegalArgumentException expected) { check(Files.readString(file).equals(before)); }
            TabConfigFile.save(file, TabConfigFile.values(defaults));
            check(new TabSettings.Store(file).current(System.nanoTime()).equals(defaults));
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(dir);
        }
        System.out.println("Tab position smoke test passed");
    }
}
