package com.magg27.tabbuso;

public interface Backend {
    int abiVersion();
    long layout(int available, int maximum, int rows, int adaptive, int divisor);
    long batch(java.nio.ByteBuffer buffer, int count, int rows);
    String name();
}
