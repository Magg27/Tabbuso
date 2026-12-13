import au.magg.tabbuso.Backend;
import au.magg.tabbuso.JavaBackend;
import au.magg.tabbuso.NativeEngine;
import au.magg.tabbuso.PlayerBuffer;
import java.util.Random;

public final class CompactBufferTest {
    public static void main(String[] args) {
        Backend reference = NativeEngine.backend();
        if (!reference.name().equals(args[0])) throw new AssertionError("Unexpected backend");
        Backend java = new JavaBackend();
        PlayerBuffer direct = new PlayerBuffer(reference, false);
        PlayerBuffer compact = new PlayerBuffer(java, true);
        PlayerBuffer positions = new PlayerBuffer(java, true);
        int[] counts = {0, 1, 5, 17, 237, 300, 1000, 65536, 237, 0};
        int[] limits = {Integer.MIN_VALUE, 0, 1, 2, 40, 1000, Integer.MAX_VALUE};
        int[] pings = {Integer.MIN_VALUE, -1, 0, 149, 150, 299, 300, 599, 600, 999, 1000, Integer.MAX_VALUE};
        Random random = new Random(20261213L);
        int cases = 0;
        for (int count : counts) {
            for (int limit : limits) {
                direct.prepareLayout(count);
                compact.prepare(count);
                positions.prepareLayout(count);
                if (!direct.needsRecords() || !compact.needsRecords() || positions.needsRecords()) throw new AssertionError("Storage mode");
                for (int i = 0; i < count; i++) {
                    int width = random.nextInt(512), ping = pings[i % pings.length], flags = random.nextInt(), order = random.nextInt();
                    if ((i & 1) == 1) ping = random.nextInt(1600) - 100;
                    direct.set(i, width, ping, flags, order);
                    compact.set(i, width, ping, flags, order);
                }
                direct.compute(reference, limit);
                compact.compute(java, limit);
                positions.compute(java, limit);
                if (direct.columns() != compact.columns() || direct.rows() != compact.rows() || direct.columns() != positions.columns() || direct.rows() != positions.rows()) throw new AssertionError("Layout mismatch");
                for (int i = 0; i < count; i++) {
                    if (direct.column(i) != compact.column(i) || direct.row(i) != compact.row(i) || direct.pingIcon(i) != compact.pingIcon(i) || direct.column(i) != positions.column(i) || direct.row(i) != positions.row(i)) throw new AssertionError("Record mismatch at " + i);
                }
                if (positions.capacityBytes() != 0 || direct.capacityBytes() != 32 * compact.capacityBytes()) throw new AssertionError("Capacity mismatch");
                for (PlayerBuffer buffer : new PlayerBuffer[]{direct, compact, positions}) {
                    for (int index : new int[]{-1, count}) {
                        try {
                            buffer.column(index);
                            throw new AssertionError("Invalid index accepted");
                        } catch (IndexOutOfBoundsException expected) {
                        }
                    }
                }
                cases++;
            }
        }
        positions.prepareLayout(1);
        positions.compute(java, 1);
        try {
            positions.pingIcon(0);
            throw new AssertionError("Layout-only ping accepted");
        } catch (IllegalStateException expected) {
        }
        try {
            positions.set(0, 0, 0, 0, 0);
            throw new AssertionError("Layout-only write accepted");
        } catch (IllegalStateException expected) {
        }
        for (int count : new int[]{-1, 65537}) {
            try {
                positions.prepareLayout(count);
                throw new AssertionError("Invalid count accepted");
            } catch (IllegalArgumentException expected) {
            }
        }
        System.out.printf("%s: %d compact and layout-only parity cases passed; retained payload direct=%d compact=%d layout-only=%d bytes%n", reference.name(), cases, direct.capacityBytes(), compact.capacityBytes(), positions.capacityBytes());
    }
}
