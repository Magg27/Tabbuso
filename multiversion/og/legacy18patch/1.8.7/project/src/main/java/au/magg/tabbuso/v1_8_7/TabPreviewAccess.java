package au.magg.tabbuso.v1_8_7;

import au.magg.tabbuso.core.*;

import au.magg.tabbuso.v1_8_7.LegacyGraphics;

public interface TabPreviewAccess {
    TabRenderer tabbuso$createPreview();
    boolean tabbuso$preparePreview(TabRenderer renderer, LegacyGraphics graphics, TabSettings settings);
}
