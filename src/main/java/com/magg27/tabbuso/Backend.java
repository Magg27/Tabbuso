package com.magg27.tabbuso;

public interface Backend {
    int abiVersion();
    long layout(int available, int maximum, int rows, int adaptive, int divisor);
    String name();
}
