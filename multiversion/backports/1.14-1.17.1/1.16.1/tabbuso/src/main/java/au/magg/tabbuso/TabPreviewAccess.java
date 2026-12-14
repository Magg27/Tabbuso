package au.magg.tabbuso.v1_16_1;

import au.magg.tabbuso.v1_16_1.LegacyGraphics;

public interface TabPreviewAccess {
    TabRenderer tabbuso$createPreview();
    boolean tabbuso$preparePreview(TabRenderer renderer, LegacyGraphics graphics, TabSettings settings);
}
