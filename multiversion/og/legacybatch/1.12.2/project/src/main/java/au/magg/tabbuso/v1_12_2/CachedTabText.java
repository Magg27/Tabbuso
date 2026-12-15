package au.magg.tabbuso.v1_12_2;

import au.magg.tabbuso.core.*;


public final class CachedTabText {
    private static volatile long generation;
    private CachedTabText() {}
    public static String wrap(String text) { return text; }
    public static long epoch() { return generation; }
    public static void invalidateFonts() { generation++; }
    public static void report() {}
}
