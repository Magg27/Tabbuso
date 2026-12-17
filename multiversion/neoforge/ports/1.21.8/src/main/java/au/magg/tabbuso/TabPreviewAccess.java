package au.magg.tabbuso;

import net.minecraft.client.gui.GuiGraphics;

public interface TabPreviewAccess {
    TabRenderer tabbuso$createPreview();
    boolean tabbuso$preparePreview(TabRenderer renderer, GuiGraphics graphics, TabSettings settings);
}
