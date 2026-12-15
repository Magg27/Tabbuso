package au.magg.tabbuso.v1_13_2;

import au.magg.tabbuso.core.*;

import au.magg.tabbuso.v1_13_2.LegacyGraphics;

public interface TabPreviewAccess {
    TabRenderer tabbuso$createPreview();
    boolean tabbuso$preparePreview(TabRenderer renderer, LegacyGraphics graphics, TabSettings settings);
}
