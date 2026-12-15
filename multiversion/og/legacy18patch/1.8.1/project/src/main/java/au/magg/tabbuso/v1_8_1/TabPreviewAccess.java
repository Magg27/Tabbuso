package au.magg.tabbuso.v1_8_1;

import au.magg.tabbuso.core.*;

import au.magg.tabbuso.v1_8_1.LegacyGraphics;

public interface TabPreviewAccess {
    void tabbuso$clearRenderer();
    TabRenderer tabbuso$createPreview();
    boolean tabbuso$preparePreview(TabRenderer renderer, LegacyGraphics graphics, TabSettings settings);
}
