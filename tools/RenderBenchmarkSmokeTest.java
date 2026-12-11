import au.magg.tabbuso.TabRenderBenchmark;
import java.util.ArrayList;

public final class RenderBenchmarkSmokeTest {
    public static void main(String[] args) {
        var messages = new ArrayList<String>();
        var benchmark = new TabRenderBenchmark(true, messages::add);
        long start = 10_000_000_000L;
        for (int i = 0; i <= 5600; i++) {
            long now = start + i * 10_000_000L;
            benchmark.begin(now, 240);
            benchmark.end(now + 1_000_000L);
        }
        var results = messages.stream().filter(s -> s.contains("result phase=")).toList();
        if (results.size() != 8 || !messages.getLast().endsWith("complete")) throw new AssertionError(messages);
        for (String result : results) {
            if (!result.contains("frames=500 fps=100.00 frame_ms=10.0000 draw_cpu_ms=1.0000 draw_max_ms=1.0000 players_avg=240.0")) throw new AssertionError(result);
        }
        if (!results.get(0).contains("mode=FULL") || !results.get(6).contains("mode=NO_DRAW") || !results.get(7).contains("mode=FULL")) throw new AssertionError(results);
        benchmark.interrupt();
        if (benchmark.begin(start + 100_000_000_000L, 240) != TabRenderBenchmark.Mode.FULL) throw new AssertionError();
        var interrupted = new TabRenderBenchmark(true, messages::add);
        interrupted.begin(start, 240);
        interrupted.end(start + 1_000_000L);
        interrupted.interrupt();
        if (interrupted.begin(start + 50_000_000_000L, 240) != TabRenderBenchmark.Mode.FULL) throw new AssertionError();
        if (new TabRenderBenchmark(false, s -> { throw new AssertionError(s); }).begin(start, 240) != TabRenderBenchmark.Mode.FULL) throw new AssertionError();
        results.forEach(System.out::println);
        System.out.println("Render benchmark smoke test passed");
    }
}
