import au.magg.tabbuso.Backend;
import au.magg.tabbuso.NativeEngine;
import au.magg.tabbuso.PlayerBuffer;
import java.util.Locale;
import java.util.Random;

public final class JavaBufferBench {
    private static volatile long sink;

    private static void run(String variant, Backend backend, int[] pings, boolean positions, long duration, boolean report) {
        PlayerBuffer buffer = new PlayerBuffer();
        int count = pings.length;
        long start = System.nanoTime(), elapsed, batches = 0, checksum = 0;
        do {
            for (int b = 0; b < 32; b++) {
                int limit = 35 + (int)(batches % 11);
                if (positions) buffer.prepareLayout(count);
                else buffer.prepare(count);
                if (buffer.needsRecords()) {
                    for (int i = 0; i < count; i++) buffer.set(i, 100, pings[i], 0, i);
                }
                buffer.compute(backend, limit);
                checksum += buffer.columns() + buffer.rows();
                for (int i = 0; i < count; i++) {
                    checksum += buffer.column(i) + buffer.row(i);
                    if (!positions) checksum += buffer.pingIcon(i);
                }
                batches++;
            }
            elapsed = System.nanoTime() - start;
        } while (elapsed < duration);
        sink = checksum;
        if (report) System.out.printf(Locale.ROOT, "%s %s players=%d batches=%d ns_per_batch=%.2f buffer_bytes=%d checksum=%d%n", variant, positions ? "positions" : "pipeline", count, batches, (double)elapsed / batches, buffer.capacityBytes(), checksum);
    }

    public static void main(String[] args) {
        Backend backend = NativeEngine.backend();
        String expected = args[0].startsWith("java-") ? "java" : args[0];
        if (!backend.name().equalsIgnoreCase(expected)) throw new AssertionError("Wrong backend");
        for (int count : new int[]{300, 1000, 10000}) {
            int[] pings = new int[count];
            Random random = new Random(20261213L);
            for (int i = 0; i < count; i++) pings[i] = random.nextInt(1251) - 1;
            for (boolean positions : new boolean[]{false, true}) {
                run(args[0], backend, pings, positions, 600_000_000L, false);
                run(args[0], backend, pings, positions, 900_000_000L, true);
            }
        }
    }
}
