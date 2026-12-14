package au.magg.tabbuso.v1_20_3;

import net.minecraft.util.FormattedCharSequence;

public final class CachedTabText {
    private static volatile long generation;
    private CachedTabText() {}
    public static FormattedCharSequence wrap(FormattedCharSequence text) { return text; }
    public static long epoch() { return generation; }
    public static void invalidateFonts() { generation++; }
    public static void report() {}
}
