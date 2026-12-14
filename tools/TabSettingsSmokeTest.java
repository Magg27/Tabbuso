import au.magg.tabbuso.TabSettings;
import java.nio.file.Files;
import java.util.Properties;

public final class TabSettingsSmokeTest {
    private static void check(boolean condition) {
        if (!condition) throw new AssertionError();
    }

    public static void main(String[] args) throws Exception {
        var dir = Files.createTempDirectory("tabbuso-config-test");
        var path = dir.resolve("tabbuso.properties");
        try {
            var store = new TabSettings.Store(path);
            check(store.current(0).equals(TabSettings.DEFAULT));
            check(Files.exists(path));
            Files.writeString(path, "tabGuiScale=0.8\nmaxCount=80\nlayoutMode=COLUMNS\ncolumns=4\ncustomHeader=null\nautoFit=false\n");
            check(store.current(100).equals(TabSettings.DEFAULT));
            var s = store.current(1_000_000_000L);
            check(Math.abs(s.factor(2) - 0.4f) < 0.00001f);
            check(s.playerCount(227) == 80 && s.rowLimit(227, 80) == 20);
            check(s.customHeader().equals("null") && !s.autoFit());
            Files.writeString(path, "tabGuiScale=NaN\n");
            check(store.current(2_000_000_000L).equals(s));
            Files.writeString(path, "tabGuiScale=1\nlayoutMode=ADAPTIVE\nadaptiveDivisor=5\n");
            s = store.current(3_000_000_000L);
            check(s.playerCount(227) == 227 && s.layoutMode() == TabSettings.Mode.ADAPTIVE);
            check(Math.abs(s.factor(4) - 0.25f) < 0.00001f);
            Files.writeString(path, "maxCount=1000\nlayoutMode=ADAPTIVE\nadaptiveDivisor=invalid\n");
            s = store.current(4_000_000_000L);
            check(s.playerCount(227) == 227 && s.layoutMode() == TabSettings.Mode.ADAPTIVE);
            check(s.factor(3) == 1f);
            check(TabSettings.DEFAULT.playerCount(100000) == 65536);
            check(TabSettings.DEFAULT.rowLimit(227, 227) == 40);
            var p = new Properties();
            p.setProperty("adaptive", "true");
            check(TabSettings.parse(p).layoutMode() == TabSettings.Mode.ADAPTIVE);
            System.out.println("Tab settings smoke test passed");
        } finally {
            Files.deleteIfExists(path);
            Files.deleteIfExists(dir);
        }
    }
}
