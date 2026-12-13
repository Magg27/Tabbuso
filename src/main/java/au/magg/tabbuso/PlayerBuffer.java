package au.magg.tabbuso;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public final class PlayerBuffer {
    public static final int STRIDE = 32;
    public static final int MAX_PLAYERS = 65_536;
    private final boolean compact;
    private ByteBuffer data;
    private byte[] icons;
    private boolean layoutOnly;
    private int count;
    private long layout;

    public PlayerBuffer() {
        this(NativeEngine.backend(), Boolean.parseBoolean(System.getProperty("tabbuso.javaCompact", "true")));
    }

    public PlayerBuffer(Backend backend, boolean compact) {
        this.compact = compact && backend instanceof JavaBackend;
    }

    private void reset(int count) {
        if (count < 0 || count > MAX_PLAYERS) {
            throw new IllegalArgumentException("Invalid player count: " + count);
        }
        this.count = count;
        layout = 0;
    }

    public void prepare(int count) {
        reset(count);
        layoutOnly = false;
        if (compact) {
            int required = Math.max(1, count);
            if (icons == null || icons.length < required) {
                icons = new byte[Math.max(1, Integer.highestOneBit(required - 1) << 1)];
            }
        } else {
            int required = Math.max(1, count) * STRIDE;
            if (data == null || data.capacity() < required) {
                int capacity = Math.max(STRIDE, Integer.highestOneBit(required - 1) << 1);
                data = ByteBuffer.allocateDirect(capacity).order(ByteOrder.nativeOrder());
            }
        }
    }

    public void prepareLayout(int count) {
        if (!compact) {
            prepare(count);
            return;
        }
        reset(count);
        layoutOnly = true;
    }

    public boolean needsRecords() {
        return !layoutOnly;
    }

    public void set(int index, int nameWidth, int ping, int flags, int order) {
        checkIndex(index);
        if (layoutOnly) throw new IllegalStateException("Layout-only buffer");
        if (compact) {
            icons[index] = (byte) JavaBackend.pingIcon(ping);
        } else {
            int base = index * STRIDE;
            data.putInt(base, nameWidth);
            data.putInt(base + 4, ping);
            data.putInt(base + 8, flags);
            data.putInt(base + 12, order);
        }
    }

    public void compute(Backend backend, int rows) {
        if (compact && !(backend instanceof JavaBackend)) {
            throw new IllegalArgumentException("Compact buffer requires Java backend");
        }
        long result = compact ? backend.layout(count, 0, rows, 0, 1) : backend.batch(data, count, rows);
        if (result < 0) {
            throw new IllegalStateException("Batch rejected buffer");
        }
        layout = result;
    }

    public int columns() { return (int) (layout >>> 32); }
    public int rows() { return (int) layout; }

    public int column(int index) {
        checkIndex(index);
        return compact ? index / rows() : data.getInt(index * STRIDE + 16);
    }

    public int row(int index) {
        checkIndex(index);
        return compact ? index % rows() : data.getInt(index * STRIDE + 20);
    }

    public int pingIcon(int index) {
        checkIndex(index);
        if (layoutOnly) throw new IllegalStateException("Layout-only buffer has no ping records");
        return compact ? icons[index] : data.getInt(index * STRIDE + 24);
    }

    public int capacityBytes() {
        return compact ? (icons == null ? 0 : icons.length) : (data == null ? 0 : data.capacity());
    }

    private void checkIndex(int index) {
        if (index < 0 || index >= count) {
            throw new IndexOutOfBoundsException(index);
        }
    }

    public static void validate(ByteBuffer buffer, int count) {
        if (buffer == null || !buffer.isDirect() || buffer.isReadOnly() || buffer.order() != ByteOrder.nativeOrder() || buffer.position() != 0 || buffer.limit() != buffer.capacity() || buffer.alignmentOffset(0, 4) != 0 || count < 0 || count > MAX_PLAYERS || (long) count * STRIDE > buffer.capacity()) {
            throw new IllegalArgumentException("Invalid native player buffer");
        }
    }
}
