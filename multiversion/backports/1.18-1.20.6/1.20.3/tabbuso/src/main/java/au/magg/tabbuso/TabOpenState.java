package au.magg.tabbuso.v1_20_3;

public final class TabOpenState {
    private boolean visible;

    public boolean open() {
        boolean changed = !visible;
        visible = true;
        return changed;
    }

    public boolean hide() {
        boolean changed = visible;
        visible = false;
        return changed;
    }

    public void reset() { visible = false; }
}
