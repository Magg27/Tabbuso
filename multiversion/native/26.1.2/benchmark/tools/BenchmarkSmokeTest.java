import au.magg.tabbench.Population;
import au.magg.tabbench.FrameStats;

public final class BenchmarkSmokeTest {
    public static void main(String[] args) {
        int[] counts={20,80,372,800,1200,800,360,20,1,1};
        for (int i=0;i<counts.length;i++) {
            long t=i*Population.PHASE_NANOS;
            if (Population.phase(t)!=i || Population.count(t)!=counts[i]) throw new AssertionError("phase "+i);
        }
        for (int i=0;i<20;i++) if (Population.count(60_000_000_000L+i*500_000_000L)!=360+2*i) throw new AssertionError("churn");
        var stats=new FrameStats();
        for(int i=0;i<100;i++) stats.add(4_000_000);
        if (!stats.report().contains("fps=250.00") || !stats.report().contains("p99_ms=4.000")) throw new AssertionError(stats.report());
        stats.add(100_000_000);
        if (!stats.report().contains("max_ms=100.000")) throw new AssertionError(stats.report());
        System.out.println("Benchmark schedule, churn and frame statistics passed");
    }
}
