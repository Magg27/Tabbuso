import au.magg.tabbuso.AdaptiveLayout;
import au.magg.tabbuso.PopulationStress;
import au.magg.tabbuso.TabLayout;

public final class PopulationStressSmokeTest {
    public static void main(String[] args) {
        int cases = 0;
        int[] expected = {20,80,372,800,1200,800,360,20,1,1};
        for (int phase = 0; phase < expected.length; phase++) {
            long time = phase * 10_000_000_000L;
            if (PopulationStress.phase(time) != phase || PopulationStress.count(time) != expected[phase]) throw new AssertionError("phase " + phase);
        }
        for (int[] resolution : new int[][]{{640,360},{1280,720},{1920,1080},{2560,1440},{3440,1440},{3840,2160}}) {
            for (float scale : new float[]{0.8f,1f,1.3f,1.4f,2f}) {
                AdaptiveLayout state = new AdaptiveLayout();
                TabLayout layout = new TabLayout();
                for (long time = 0; time <= 90_000_000_000L; time += 250_000_000L) {
                    int count = PopulationStress.count(time);
                    int cell = 16;
                    for (int i = 0; i < count; i++) cell = Math.max(cell, PopulationStress.name(i).length() * 6 + 22);
                    var input = new AdaptiveLayout.Input(count, cell, resolution[0], resolution[1], scale);
                    var result = state.select(input, wrap -> new AdaptiveLayout.Text(Math.min(wrap, 500), 1 + 499 / wrap, 1 + 299 / wrap), false, time);
                    layout.computeColumns(count, result.columns());
                    if (layout.rows() != result.rows() || layout.columns() != result.columns() || layout.columns() * layout.rows() < count || result.scale() > scale || result.scale() <= 0 || result.width() * result.scale() > resolution[0] - 4 + 0.01 || result.height() * result.scale() > resolution[1] - 8 + 0.01) throw new AssertionError(input + " " + result);
                    cases++;
                }
            }
        }
        System.out.println("Population stress: " + cases + " simulated refreshes passed");
    }
}
