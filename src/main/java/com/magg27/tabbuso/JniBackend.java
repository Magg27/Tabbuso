package com.magg27.tabbuso;

public final class JniBackend implements Backend {
    private static native int abiNative();
    private static native long layoutNative(int available, int maximum, int rows, int adaptive, int divisor);

    public int abiVersion() {
        return abiNative();
    }

    public long layout(int available, int maximum, int rows, int adaptive, int divisor) {
        return layoutNative(available, maximum, rows, adaptive, divisor);
    }

    public String name() {
        return "JNI";
    }
}
