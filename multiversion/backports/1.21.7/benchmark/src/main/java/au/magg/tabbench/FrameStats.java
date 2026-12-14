package au.magg.tabbench;

import java.util.Arrays;
import java.util.Locale;

public final class FrameStats {
    private long[] samples = new long[4096];
    private int count;
    private long sum, max;
    public void add(long nanos) {
        if (nanos <= 0) return;
        if (count == samples.length) samples = Arrays.copyOf(samples, count * 2);
        samples[count++] = nanos;
        sum += nanos;
        max = Math.max(max,nanos);
    }
    public int count() { return count; }
    public String report() {
        if (count == 0) return "frames=0";
        var sorted = Arrays.copyOf(samples,count);
        Arrays.sort(sorted);
        long p99 = sorted[(int)Math.ceil(count * 0.99) - 1];
        return String.format(Locale.ROOT,"frames=%d fps=%.2f frame_avg_ms=%.3f p99_ms=%.3f max_ms=%.3f", count, 1e9 * count / sum, sum / (1e6 * count), p99 / 1e6, max / 1e6);
    }
}
