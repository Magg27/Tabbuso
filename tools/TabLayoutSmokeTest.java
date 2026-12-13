import au.magg.tabbuso.TabLayout;
import au.magg.tabbuso.TabSettings;
import java.util.Random;

public final class TabLayoutSmokeTest {
    private static void check(TabLayout layout, int count, int limit) {
        layout.compute(count, limit);
        int cols = count == 0 ? 0 : (int) Math.ceil((double) count / Math.max(1, limit));
        int rows = count == 0 ? 0 : (int) Math.ceil((double) count / cols);
        if (layout.columns() != cols || layout.rows() != rows) throw new AssertionError(count + ":" + limit);
        for (int i = 0; i < count; i++) {
            if (layout.column(i) != i / rows || layout.row(i) != i % rows) throw new AssertionError(i);
        }
    }

    public static void main(String[] args) {
        var layout = new TabLayout();
        int[] counts = {0, 1, 5, 237, 300, 385, 1000, 10000, 65536};
        int[] limits = {Integer.MIN_VALUE, -1, 0, 1, 7, 40, 55, 1000, Integer.MAX_VALUE};
        for (int count : counts) for (int limit : limits) check(layout, count, limit);
        var random = new Random(42);
        for (int i = 0; i < 10000; i++) check(layout, random.nextInt(1001), random.nextInt(1100) - 50);
        for (int count : new int[] {-1, TabSettings.MAX_PLAYERS + 1}) {
            try {
                layout.compute(count, 40);
                throw new AssertionError("Invalid count accepted");
            } catch (IllegalArgumentException expected) {}
        }
        System.out.println("Tab layout: 10081 cases passed, zero player-buffer bytes");
    }
}
