package au.magg.tabbuso;

public final class TabBackdrop {
    private static final int COLOR = 0x80000000;

    @FunctionalInterface
    public interface Fill {
        void rect(int x1, int y1, int x2, int y2, int color);
    }

    private TabBackdrop() {}

    public static void draw(int width, int gridWidth, int gridY, int rows, int footerY, int headers, int footers, int rowHeight, Fill fill) {
        int gridBottom = gridY + rows * rowHeight;
        int footerBottom = footerY + footers * rowHeight;
        if (rows > 0 && width == gridWidth + 2) {
            fill.rect(0, headers > 0 ? -1 : gridY - 1, width, footers > 0 ? footerBottom : gridBottom, COLOR);
            return;
        }
        if (headers > 0) fill.rect(0, -1, width, headers * rowHeight, COLOR);
        if (rows > 0) {
            int left = (width - gridWidth) / 2;
            fill.rect(left - 1, gridY - 1, left + gridWidth + 1, gridBottom, COLOR);
        }
        if (footers > 0) fill.rect(0, footerY - 1, width, footerBottom, COLOR);
    }
}
