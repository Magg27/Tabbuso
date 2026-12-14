import au.magg.tabbuso.TabDecorationClock;
import au.magg.tabbuso.TabVisualState;
import java.util.List;

public final class DecorationSmokeTest {
    private record Grid(int columns, int rows, int x, int y, float scale, List<Integer> pings) {}
    public static void main(String[] args) {
        var clock = new TabDecorationClock();
        var state = new TabVisualState();
        var grid = new Grid(11, 110, 0, 10, 0.5f, List.of(20, 40, 100));
        if (!state.changed(grid, false)) throw new AssertionError("initial grid");
        int samples = 0, gridRefreshes = 0;
        for (long now = 0; now < 10_000_000_000L; now += 10_000_000L) {
            if (clock.sample(now, false)) {
                samples++;
                if (state.changed(grid, false)) throw new AssertionError("text-only animation dirtied grid");
            }
            if (now % 250_000_000L == 0) gridRefreshes++;
        }
        if (samples != 50 || gridRefreshes != 40) throw new AssertionError("independent clocks");
        if (!state.changed(new Grid(11, 110, 0, 10, 0.5f, List.of(20, 41, 100)), false)) throw new AssertionError("ping mutation");
        if (!state.changed(new Grid(11, 110, 0, 19, 0.5f, List.of(20, 41, 100)), false)) throw new AssertionError("geometry mutation");
        clock.reset();
        if (!clock.sample(1, false) || clock.sample(2, false) || !clock.sample(3, true)) throw new AssertionError("reset or force");
        System.out.println("Decoration clock: 50 text samples, 40 independent grid refreshes; unchanged geometry, ping and geometry changes passed");
    }
}
