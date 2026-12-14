package au.magg.tabbuso.v1_16_1;

import net.minecraft.network.chat.FormattedText;

public final class CachedTabText {
    private static volatile long generation;
    private CachedTabText() {}
    public static FormattedText wrap(FormattedText text) { return text; }
    public static long epoch() { return generation; }
    public static void invalidateFonts() { generation++; }
    public static void report() {}
}
