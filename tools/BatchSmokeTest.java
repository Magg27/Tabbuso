import com.magg27.tabbuso.NativeEngine;
import com.magg27.tabbuso.PlayerBuffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public final class BatchSmokeTest {
    public static void main(String[] args) {
        var backend = NativeEngine.backend();
        if (!backend.name().equals(args[0]) || backend.abiVersion() != 2) {
            throw new AssertionError("Backend mismatch");
        }
        var buffer = new PlayerBuffer();
        for (int count : new int[]{0, 1, 5, 237, 1000, 65536, 237, 0}) {
            buffer.prepare(count);
            int[] pings = {-1, 0, 149, 150, 299, 300, 599, 600, 999, 1000};
            int[] icons = {5, 0, 0, 1, 1, 2, 2, 3, 3, 4};
            for (int i = 0; i < count; i++) {
                buffer.set(i, 100, pings[i % pings.length], 0, i);
            }
            buffer.compute(backend, 40);
            int columns = count == 0 ? 0 : 1 + (count - 1) / 40;
            int rows = count == 0 ? 0 : 1 + (count - 1) / columns;
            if (buffer.columns() != columns || buffer.rows() != rows) {
                throw new AssertionError("Invalid layout for " + count);
            }
            for (int i = 0; i < count; i++) {
                if (buffer.column(i) != i / rows || buffer.row(i) != i % rows || buffer.pingIcon(i) != icons[i % icons.length]) {
                    throw new AssertionError("Invalid record " + i);
                }
            }
            System.out.printf("%s: %d players, %d x %d, %d bytes PASS%n", backend.name(), count, columns, rows, buffer.capacityBytes());
        }
        for (var invalid : new ByteBuffer[]{ByteBuffer.allocate(32), ByteBuffer.allocateDirect(31).order(ByteOrder.nativeOrder()), ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asReadOnlyBuffer()}) {
            try {
                backend.batch(invalid, 1, 40);
                throw new AssertionError("Invalid buffer accepted");
            } catch (IllegalArgumentException expected) {
            }
        }
        System.out.println("Batch smoke test passed");
    }
}
