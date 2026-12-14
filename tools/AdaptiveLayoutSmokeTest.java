import au.magg.tabbuso.AdaptiveLayout;
import au.magg.tabbuso.TabLayout;
import java.util.Random;

public final class AdaptiveLayoutSmokeTest {
    private static final AdaptiveLayout.Text EMPTY = new AdaptiveLayout.Text(0, 0, 0);
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    private static void verify(AdaptiveLayout.Input input, AdaptiveLayout.Result result, AdaptiveLayout.Measure measure) {
        check(result.scale() > 0 && result.scale() <= input.preferredScale(), "scale " + result);
        check(result.width() * (double)result.scale() <= input.screenWidth() - 4 + 0.001, "width " + result);
        check(result.height() * (double)result.scale() <= input.screenHeight() - 8 + 0.001, "height " + result);
        check(result.columns() * (long)result.rows() >= input.count(), "capacity " + result);
        var layout = new TabLayout();
        layout.computeColumns(input.count(), result.columns());
        check(layout.columns() == result.columns() && layout.rows() == result.rows(), "renderer parity " + result);
        var text = measure.measure(result.wrapWidth());
        int grid = result.columns() == 0 ? 0 : result.columns() * (input.cellWidth() + 5) - 5;
        check(result.width() == Math.max(grid, text.width()) + 2, "text width " + result);
        check(result.height() == (text.headerLines() == 0 ? 0 : 9 * text.headerLines() + 1) + result.rows() * 9 + (input.count() == 0 ? 0 : 1) + 9 * text.footerLines() + 2, "text height " + result);
    }
    private static double brute(AdaptiveLayout.Input input, AdaptiveLayout.Text text) {
        double best = 0;
        for (int c = input.count() == 0 ? 0 : 1; c <= input.count(); c++) {
            int rows = c == 0 ? 0 : 1 + (input.count() - 1) / c;
            long grid = c == 0 ? 0 : c * (input.cellWidth() + 5L) - 5;
            long width = Math.max(grid, text.width()) + 2;
            int height = (text.headerLines() == 0 ? 0 : 9 * text.headerLines() + 1) + rows * 9 + (input.count() == 0 ? 0 : 1) + 9 * text.footerLines() + 2;
            best = Math.max(best, Math.min(input.preferredScale(), Math.min((input.screenWidth() - 4.0) / width, (input.screenHeight() - 8.0) / height)));
        }
        return best;
    }
    public static void main(String[] args) {
        var rng = new Random(27);
        for (int i = 0; i < 5000; i++) {
            var input = new AdaptiveLayout.Input(rng.nextInt(1001), 16 + rng.nextInt(500), 5 + rng.nextInt(3840), 9 + rng.nextInt(2160), (1 + rng.nextInt(80)) / 10f);
            var text = new AdaptiveLayout.Text(rng.nextInt(800), rng.nextInt(8), rng.nextInt(8));
            var result = AdaptiveLayout.solve(input, wrap -> text);
            verify(input, result, wrap -> text);
            double optimum = brute(input, text);
            check(Math.abs(result.scale() - optimum) <= Math.max(0.000002, optimum * 0.000002), "optimum " + input + " " + result + " " + optimum);
        }
        AdaptiveLayout.Measure wrapped = wrap -> new AdaptiveLayout.Text(Math.min(wrap, 1200), 1 + 1199 / wrap, 1 + 899 / wrap);
        for (int count : new int[]{0, 1, 20, 80, 372, 800, 10000, 65536}) {
            for (float scale : new float[]{0.025f, 0.5f, 1f, 1.4f, 8f}) {
                var input = new AdaptiveLayout.Input(count, 190, 1920, 1080, scale);
                verify(input, AdaptiveLayout.solve(input, wrapped), wrapped);
            }
        }
        var state = new AdaptiveLayout();
        int[] calls = {0};
        AdaptiveLayout.Measure measured = wrap -> { calls[0]++; return EMPTY; };
        var a = new AdaptiveLayout.Input(372, 190, 1920, 1080, 1.4f);
        var first = state.select(a, measured, false, 0);
        int initialCalls = calls[0];
        check(first.equals(state.select(a, measured, false, 250_000_000)), "stable input");
        check(calls[0] == initialCalls, "recomputed unchanged layout");
        var b = new AdaptiveLayout.Input(373, 190, 1920, 1080, 1.4f);
        verify(b, state.select(b, measured, false, 500_000_000), measured);
        state.reset();
        var c = new AdaptiveLayout.Input(800, 190, 1920, 1080, 1.4f);
        verify(c, state.select(c, measured, false, 750_000_000), measured);
        state.reset();
        var before = new AdaptiveLayout.Input(241, 190, 1920, 1080, 2f);
        var after = new AdaptiveLayout.Input(240, 190, 1920, 1080, 2f);
        check(state.select(before, measured, false, 0).columns() == 5, "initial columns");
        var stable = state.select(after, measured, false, 250_000_000);
        check(stable.columns() == 5 && stable.rows() == 48, "player update without layout jump");
        check(state.select(after, measured, false, 749_999_999).columns() == 5, "hysteresis too short");
        check(state.select(after, measured, false, 750_000_000).columns() == 4, "hysteresis did not expire");
        var many = new AdaptiveLayout.Input(800, 190, 1920, 1080, 2f);
        var immediate = state.select(many, measured, false, 1_000_000_000);
        check(immediate.columns() == AdaptiveLayout.solve(many, measured).columns(), "significant change delayed");
        var longHeader = new AdaptiveLayout.Text(1200, 4, 4);
        verify(many, state.select(many, wrap -> longHeader, true, 1_250_000_000), wrap -> longHeader);
        System.out.println("Adaptive layout: 5000 exhaustive-column comparisons, 40 wrapped-text edge cases, hysteresis, cache and player update checks passed");
        for (int n : new int[]{120, 372, 800}) {
            var input = new AdaptiveLayout.Input(n, 190, 1920, 1080, 1.4f);
            System.out.println("Example " + n + " players: " + AdaptiveLayout.solve(input, wrapped));
        }
    }
}
