package au.magg.tabbuso.v1_8_3;

import au.magg.tabbuso.core.*;

import au.magg.tabbuso.v1_8_3.LegacyGraphics;

public interface TabPreviewAccess {
    TabRenderer tabbuso$createPreview();
    boolean tabbuso$preparePreview(TabRenderer renderer, LegacyGraphics graphics, TabSettings settings);
}
