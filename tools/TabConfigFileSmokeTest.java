import au.magg.tabbuso.TabSettings;
import au.magg.tabbuso.TabConfigFile;
import java.nio.file.Files;

public final class TabConfigFileSmokeTest {
    public static void main(String[] args) throws Exception {
        var dir = Files.createTempDirectory("tabbuso-save-");
        var file = dir.resolve("tabbuso.properties");
        try {
            var store = new TabSettings.Store(file);
            var original = store.current(0);
            var p = TabConfigFile.values(original);
            p.setProperty("maxCount", "800");
            p.setProperty("maxRows", "75");
            p.setProperty("tabGuiScale", "1.5");
            p.setProperty("adaptiveDivisor", "7");
            p.setProperty("customHeader", "  a=b: 世界\\test");
            var expected = TabSettings.parse(p);
            TabConfigFile.save(file, p);
            if (!store.current(1_000_000_000L).equals(expected)) throw new AssertionError("round trip");
            var bytes = Files.readString(file);
            if (bytes.contains("adaptiveDivisor")) throw new AssertionError("obsolete divisor saved");
            p.setProperty("maxCount", "-1");
            try {
                TabConfigFile.save(file, p);
                throw new AssertionError("invalid save accepted");
            } catch (IllegalArgumentException expectedError) {
                if (!Files.readString(file).equals(bytes)) throw new AssertionError("invalid save changed file");
            }
            TabConfigFile.save(file, TabConfigFile.values(TabSettings.DEFAULT));
            if (!store.current(2_000_000_000L).equals(original)) throw new AssertionError("reset");
            System.out.println("Tab config file smoke test passed");
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(dir);
        }
    }
}
