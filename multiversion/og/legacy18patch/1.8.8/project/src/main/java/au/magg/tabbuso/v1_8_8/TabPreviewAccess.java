package au.magg.tabbuso.v1_8_8;

import au.magg.tabbuso.core.*;

import au.magg.tabbuso.v1_8_8.LegacyGraphics;

public interface TabPreviewAccess {
    TabRenderer tabbuso$createPreview();
    boolean tabbuso$preparePreview(TabRenderer renderer, LegacyGraphics graphics, TabSettings settings);
}
