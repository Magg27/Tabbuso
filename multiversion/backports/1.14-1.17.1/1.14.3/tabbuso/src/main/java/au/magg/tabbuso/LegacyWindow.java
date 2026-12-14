package au.magg.tabbuso.v1_14_3;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;

public final class LegacyWindow {
    private LegacyWindow() {}
    public static Window get(Minecraft client) { return client.window; }
}
