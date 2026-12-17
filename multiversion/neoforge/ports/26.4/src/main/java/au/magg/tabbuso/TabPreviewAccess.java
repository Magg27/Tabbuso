package au.magg.tabbuso;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public interface TabPreviewAccess {
    TabRenderer tabbuso$createPreview();
    boolean tabbuso$preparePreview(TabRenderer renderer, GuiGraphicsExtractor graphics, TabSettings settings);
}
