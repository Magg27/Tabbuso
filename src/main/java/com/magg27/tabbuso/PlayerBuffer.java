package com.magg27.tabbuso;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public final class PlayerBuffer {
    public static final int STRIDE = 32;
    public static final int MAX_PLAYERS = 65_536;
    private ByteBuffer data;
    private int count;
    private long layout;

    public void prepare(int count) {
        if (count < 0 || count > MAX_PLAYERS) {
            throw new IllegalArgumentException("Invalid player count: " + count);
        }
        int required = Math.max(1, count) * STRIDE;
        if (data == null || data.capacity() < required) {
            int capacity = Math.max(STRIDE, Integer.highestOneBit(required - 1) << 1);
            data = ByteBuffer.allocateDirect(capacity).order(ByteOrder.nativeOrder());
        }
        this.count = count;
        layout = 0;
    }

    public void set(int index, int nameWidth, int ping, int flags, int order) {
        int base = offset(index);
        data.putInt(base, nameWidth);
        data.putInt(base + 4, ping);
        data.putInt(base + 8, flags);
        data.putInt(base + 12, order);
    }

    public void compute(Backend backend, int rows) {
        long result = backend.batch(data, count, rows);
        if (result < 0) {
            throw new IllegalStateException("Native batch rejected buffer");
        }
        layout = result;
    }

    public int columns() { return (int) (layout >>> 32); }
    public int rows() { return (int) layout; }
    public int column(int index) { return data.getInt(offset(index) + 16); }
    public int row(int index) { return data.getInt(offset(index) + 20); }
    public int pingIcon(int index) { return data.getInt(offset(index) + 24); }
    public int capacityBytes() { return data == null ? 0 : data.capacity(); }

    private int offset(int index) {
        if (index < 0 || index >= count) {
            throw new IndexOutOfBoundsException(index);
        }
        return index * STRIDE;
    }

    public static void validate(ByteBuffer buffer, int count) {
        if (buffer == null || !buffer.isDirect() || buffer.isReadOnly() || buffer.order() != ByteOrder.nativeOrder() || buffer.position() != 0 || buffer.limit() != buffer.capacity() || buffer.alignmentOffset(0, 4) != 0 || count < 0 || count > MAX_PLAYERS || (long) count * STRIDE > buffer.capacity()) {
            throw new IllegalArgumentException("Invalid native player buffer");
        }
    }
}
