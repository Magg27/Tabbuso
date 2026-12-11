package au.magg.tabbuso;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.CharacterVisitor;
import net.minecraft.text.OrderedText;
import org.slf4j.LoggerFactory;

public final class CachedTabText implements OrderedText {
    private static final boolean ENABLED = Boolean.parseBoolean(System.getProperty("tabbuso.glyphCache", "true"));
    private static volatile long generation;
    private static long hits, misses;
    private final OrderedText original;
    private TextRenderer renderer;
    private TextRenderer.GlyphDrawable drawable;
    private long fontGeneration;
    private float x, y;
    private int color, background;
    private boolean shadow, trackEmpty;

    private CachedTabText(OrderedText original) {
        this.original = original;
    }

    public static OrderedText wrap(OrderedText text) {
        if (!ENABLED || !text.accept((index, style, codePoint) -> !style.isObfuscated())) return text;
        return new CachedTabText(text);
    }

    public static long epoch() {
        return generation;
    }

    public static void invalidateFonts() {
        generation++;
    }

    public boolean accept(CharacterVisitor visitor) {
        return original.accept(visitor);
    }

    public TextRenderer.GlyphDrawable get(TextRenderer font, float px, float py, int tint, boolean dropShadow, boolean track, int bg) {
        if (drawable != null && fontGeneration == generation && renderer == font && x == px && y == py && color == tint && shadow == dropShadow && trackEmpty == track && background == bg) {
            hits++;
            return drawable;
        }
        misses++;
        return null;
    }

    public void put(TextRenderer font, float px, float py, int tint, boolean dropShadow, boolean track, int bg, TextRenderer.GlyphDrawable value) {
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
        long total = hits + misses;
        LoggerFactory.getLogger("Tabbuso").info("[Tabbuso glyphs] enabled={} hits={} misses={} hit_percent={}", ENABLED, hits, misses, total == 0 ? 0 : 100 * hits / total);
        hits = 0;
        misses = 0;
    }
}
