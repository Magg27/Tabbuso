package au.magg.tabbuso;

import net.minecraft.client.gui.Font;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;
import org.slf4j.LoggerFactory;

public final class CachedTabText implements FormattedCharSequence {
    private static final boolean ENABLED = Boolean.parseBoolean(System.getProperty("tabbuso.glyphCache", "true"));
    private static volatile long generation;
    private static long hits, misses;
    private final FormattedCharSequence original;
    private Font renderer;
    private Font.PreparedText drawable;
    private long fontGeneration;
    private float x, y;
    private int color, background;
    private boolean shadow, trackEmpty;

    private CachedTabText(FormattedCharSequence original) {
        this.original = original;
    }

    public static FormattedCharSequence wrap(FormattedCharSequence text) {
        if (!ENABLED || !text.accept((index, style, codePoint) -> !style.isObfuscated())) return text;
        return new CachedTabText(text);
    }

    public static long epoch() {
        return generation;
    }

    public static void invalidateFonts() {
        generation++;
    }

    public boolean accept(FormattedCharSink visitor) {
        return original.accept(visitor);
    }

    public Font.PreparedText get(Font font, float px, float py, int tint, boolean dropShadow, boolean track, int bg) {
        if (drawable != null && fontGeneration == generation && renderer == font && x == px && y == py && color == tint && shadow == dropShadow && trackEmpty == track && background == bg) {
            if (TabProfile.ENABLED) hits++;
            return drawable;
        }
        if (TabProfile.ENABLED) misses++;
        return null;
    }

    public void put(Font font, float px, float py, int tint, boolean dropShadow, boolean track, int bg, Font.PreparedText value) {
        renderer = font;
        x = px;
        y = py;
        color = tint;
        shadow = dropShadow;
        trackEmpty = track;
        background = bg;
        fontGeneration = generation;
        drawable = value;
    }

    public static void report() {
        if (!TabProfile.ENABLED) return;
        long total = hits + misses;
        LoggerFactory.getLogger("Tabbuso").info("[Tabbuso glyphs] enabled={} hits={} misses={} hit_percent={}", ENABLED, hits, misses, total == 0 ? 0 : 100 * hits / total);
        hits = 0;
        misses = 0;
    }
}
