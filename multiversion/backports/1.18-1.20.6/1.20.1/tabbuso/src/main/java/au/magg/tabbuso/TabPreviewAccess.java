package au.magg.tabbuso.v1_20_1;

import net.minecraft.client.gui.GuiGraphics;

public interface TabPreviewAccess {
    TabRenderer tabbuso$createPreview();
    boolean tabbuso$preparePreview(TabRenderer renderer, GuiGraphics graphics, TabSettings settings);
}
