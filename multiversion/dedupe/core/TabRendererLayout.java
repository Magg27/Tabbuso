package au.magg.tabbuso.core;

import java.util.ArrayList;

public final class TabRendererLayout {
    public interface Adapter {
        AdaptiveLayout.Text tabbusoMeasure(Object header, Object footer, int wrap);
        int tabbusoLines(ArrayList<?> lines, Object text, int wrap);
        void tabbusoGridWidth(int width);
        void tabbusoGeometry(int contentWidth, int gridY, int footerY, int totalHeight, float scale, float originX, float originY);
    }
    private TabRendererLayout() {}
    public static void update(Adapter adapter, TabSettings settings, int available, int count, float preferredScale, Object headerText, Object footerText, boolean textChanged, long now, int width, int height, int cellWidth, TabLayout layout, AdaptiveLayout adaptive, ArrayList<?> headerLines, ArrayList<?> footerLines) {
        boolean automatic = settings.layoutMode() == TabSettings.Mode.ADAPTIVE;
        AdaptiveLayout.Result fitted = null;
        if (automatic) {
            AdaptiveLayout.Input input = new AdaptiveLayout.Input(count, cellWidth, width, height, preferredScale);
            fitted = adaptive.select(input, wrap -> adapter.tabbusoMeasure(headerText, footerText, wrap), textChanged, now);
            layout.computeColumns(count, fitted.columns());
        } else {
            layout.compute(count, settings.rowLimit(available, count));
        }
        int gridWidth = layout.columns() == 0 ? 0 : layout.columns() * (cellWidth + 5) - 5;
        adapter.tabbusoGridWidth(gridWidth);
        int wrapWidth = automatic ? fitted.wrapWidth() : Math.max(1, Math.max(gridWidth, (int) ((width - 8) / preferredScale)));
        int hw = adapter.tabbusoLines(headerLines, headerText, wrapWidth);
        int fw = adapter.tabbusoLines(footerLines, footerText, wrapWidth);
        int contentWidth = Math.max(1, Math.max(gridWidth, Math.max(hw, fw)) + 2);
        int gridY = headerLines.isEmpty() ? 0 : headerLines.size() * 9 + 1;
        int footerY = gridY + layout.rows() * 9 + (count == 0 ? 0 : 1);
        int totalHeight = Math.max(1, footerY + footerLines.size() * 9 + 2);
        float fit = Math.min((width - 4f) / contentWidth, (height - 8f) / totalHeight);
        float scale = automatic ? Math.min(fitted.scale(), fit) : settings.autoFit() ? Math.min(preferredScale, fit) : preferredScale;
        adapter.tabbusoGeometry(contentWidth, gridY, footerY, totalHeight, scale, settings.originX(width, contentWidth * scale), settings.originY(height, totalHeight * scale));
    }
}
