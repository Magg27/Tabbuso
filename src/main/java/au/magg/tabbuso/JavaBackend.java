package au.magg.tabbuso;

import java.nio.ByteBuffer;

public final class JavaBackend implements Backend {
    public int abiVersion() {
        return 2;
    }

    public long layout(int available, int maximum, int rows, int adaptive, int divisor) {
        available = Math.max(0, available);
        int count = maximum <= 0 ? available : Math.min(available, maximum);
        if (count == 0) return 0;
        int basis = maximum <= 0 ? available : maximum;
        int limit = adaptive != 0 ? Math.max(1, basis / Math.max(1, divisor)) : Math.max(1, rows);
        int columns = 1 + (count - 1) / limit;
        int actualRows = 1 + (count - 1) / columns;
        return ((long) columns << 32) | (actualRows & 0xffffffffL);
    }

    public long batch(ByteBuffer buffer, int count, int rows) {
        PlayerBuffer.validate(buffer, count);
        long result = layout(count, 0, rows, 0, 1);
        if (count == 0) return result;
        int actualRows = (int) result;
        for (int index = 0; index < count; index++) {
            int base = index * PlayerBuffer.STRIDE;
            int ping = buffer.getInt(base + 4);
            buffer.putInt(base + 16, index / actualRows);
            buffer.putInt(base + 20, index % actualRows);
            buffer.putInt(base + 24, pingIcon(ping));
            buffer.putInt(base + 28, 0);
        }
        return result;
    }

    private static int pingIcon(int ping) {
        if (ping < 0) return 5;
        if (ping < 150) return 0;
        if (ping < 300) return 1;
        if (ping < 600) return 2;
        if (ping < 1000) return 3;
        return 4;
    }

    public String name() {
        return "Java";
    }
}
