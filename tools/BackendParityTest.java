import au.magg.tabbuso.Backend;
import au.magg.tabbuso.JavaBackend;
import au.magg.tabbuso.NativeEngine;
import au.magg.tabbuso.PlayerBuffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Random;

public final class BackendParityTest {
    private static final int[] EDGES = {Integer.MIN_VALUE, -1, 0, 1, 2, 5, 40, 149, 150, 299, 300, 599, 600, 999, 1000, 65536, Integer.MAX_VALUE};

    private static int value(Random random) {
        return random.nextBoolean() ? EDGES[random.nextInt(EDGES.length)] : random.nextInt();
    }

    public static void main(String[] args) {
        Backend reference = NativeEngine.backend();
        Backend java = new JavaBackend();
        if (!reference.name().equals(args[0]) || reference.abiVersion() != java.abiVersion()) throw new AssertionError("Backend mismatch");
        Random random = new Random(20261213L);
        for (int i = 0; i < 10000; i++) {
            int available = value(random), maximum = value(random), rows = value(random), adaptive = value(random), divisor = value(random);
            long expected = reference.layout(available, maximum, rows, adaptive, divisor);
            long actual = java.layout(available, maximum, rows, adaptive, divisor);
            if (expected != actual) throw new AssertionError("Layout mismatch at case " + i);
        }
        int cases = 0;
        for (int count : new int[]{0, 1, 5, 17, 237, 1000, 65536}) {
            int capacity = Math.max(1, count) * PlayerBuffer.STRIDE;
            ByteBuffer a = ByteBuffer.allocateDirect(capacity).order(ByteOrder.nativeOrder());
            ByteBuffer b = ByteBuffer.allocateDirect(capacity).order(ByteOrder.nativeOrder());
            for (int rows : new int[]{Integer.MIN_VALUE, 0, 1, 2, 40, 1000, Integer.MAX_VALUE}) {
                for (int index = 0; index < capacity; index += 4) {
                    int v = value(random);
                    a.putInt(index, v);
                    b.putInt(index, v);
                }
                long expected = reference.batch(a, count, rows);
                long actual = java.batch(b, count, rows);
                if (expected != actual || a.mismatch(b) != -1) throw new AssertionError("Batch mismatch: " + count + " players, " + rows + " rows");
                cases++;
            }
        }
        System.out.printf("%s versus Java: 10000 layout cases and %d full-buffer comparisons passed%n", reference.name(), cases);
    }
}
