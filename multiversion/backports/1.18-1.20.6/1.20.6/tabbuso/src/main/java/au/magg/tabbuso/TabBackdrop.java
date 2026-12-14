package au.magg.tabbuso.v1_20_6;

public final class TabBackdrop {
    private static final int COLOR = 0x80000000;

    @FunctionalInterface
    public interface Fill {
        void rect(int x1, int y1, int x2, int y2, int color);
    }

    private TabBackdrop() {}

    public static void draw(int width, int gridWidth, int gridY, int rows, int footerY, int headers, int footers, int rowHeight, Fill fill) {
        if (headers <= 0 && rows <= 0 && footers <= 0) return;
        int top = headers > 0 ? -1 : rows > 0 ? gridY - 1 : footerY - 1;
        int bottom = footers > 0 ? footerY + footers * rowHeight : rows > 0 ? gridY + rows * rowHeight : headers * rowHeight;
        if (width > 0 && bottom > top) fill.rect(0, top, width, bottom, COLOR);
    }
}
