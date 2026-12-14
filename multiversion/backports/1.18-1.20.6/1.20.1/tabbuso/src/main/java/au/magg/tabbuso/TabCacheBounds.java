package au.magg.tabbuso.v1_20_1;

public record TabCacheBounds(int x, int y, int guiWidth, int guiHeight, int pixelWidth, int pixelHeight, boolean cropped) {
    public static TabCacheBounds choose(int w, int h, int gw, int gh, int guiScale, float left, float top, float right, float bottom, float scale, boolean enabled) {
        var full = new TabCacheBounds(0, 0, gw, gh, w, h, false);
        if (!enabled || w <= 0 || h <= 0 || guiScale <= 0 || gw <= 0 || gh <= 0 || !Float.isFinite(left) || !Float.isFinite(top) || !Float.isFinite(right) || !Float.isFinite(bottom) || !Float.isFinite(scale) || scale <= 0 || right <= left || bottom <= top) return full;
        int maxX = w / guiScale, maxY = h / guiScale;
        if (left < 0 || top < 0 || right > maxX || bottom > maxY) return full;
        int step = Math.max(1, (64 + guiScale - 1) / guiScale);
        double pad = Math.max(4, 4.0 * scale);
        int x = Math.max(0, (int)Math.floor((left - pad) / step) * step);
        int y = Math.max(0, (int)Math.floor((top - pad) / step) * step);
        int endX = Math.min(maxX, (int)Math.ceil((right + pad) / step) * step);
        int endY = Math.min(maxY, (int)Math.ceil((bottom + pad) / step) * step);
        if (right + pad > maxX || bottom + pad > maxY) return full;
        int cw = endX - x, ch = endY - y;
        if (cw <= 0 || ch <= 0) return full;
        int pw = cw * guiScale, ph = ch * guiScale;
        if ((long)pw * ph * 10 >= (long)w * h * 9) return full;
        return new TabCacheBounds(x, y, cw, ch, pw, ph, true);
    }

    public static final long MAX_CACHE_PIXELS = 16_777_216L;
    public boolean fitsTextureLimit(int maxTextureSize) {
        return pixelWidth > 0 && pixelHeight > 0 && pixelWidth <= maxTextureSize && pixelHeight <= maxTextureSize && (long)pixelWidth * pixelHeight <= MAX_CACHE_PIXELS;
    }
    public long attachmentBytes() { return (long)pixelWidth * pixelHeight * 8; }
}
