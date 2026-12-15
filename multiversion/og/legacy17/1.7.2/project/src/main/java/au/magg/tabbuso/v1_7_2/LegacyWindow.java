package au.magg.tabbuso.v1_7_2;

import net.minecraft.client.Minecraft;
import net.minecraft.client.util.Window;

public final class LegacyWindow {
    private static final LegacyWindow INSTANCE = new LegacyWindow();
    private Minecraft client;
    private Window resolution;
    private int width, height, requestedScale;
    private boolean unicode;
    private LegacyWindow() {}
    public static LegacyWindow get(Minecraft client) {
        LegacyWindow w = INSTANCE;
        int width = client.width, height = client.height, requestedScale = client.options.guiScale;
        boolean unicode = client.font != null && client.font.isUnicode();
        if (w.resolution == null || w.client != client || w.width != width || w.height != height || w.requestedScale != requestedScale || w.unicode != unicode) {
            w.resolution = new Window(client.options, width, height);
            w.client = client;
            w.width = width;
            w.height = height;
            w.requestedScale = requestedScale;
            w.unicode = unicode;
        }
        return w;
    }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public int getGuiScaledWidth() { return resolution.getWidth(); }
    public int getGuiScaledHeight() { return resolution.getHeight(); }
    public int getGuiScale() { return resolution.getScaleFactor(); }
}
