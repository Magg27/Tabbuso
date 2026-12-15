package au.magg.tabbuso.v1_13_2;

import au.magg.tabbuso.core.*;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;

public final class LegacyWindow {
    private LegacyWindow() {}
    public static Window get(Minecraft client) { return client.window; }
}
