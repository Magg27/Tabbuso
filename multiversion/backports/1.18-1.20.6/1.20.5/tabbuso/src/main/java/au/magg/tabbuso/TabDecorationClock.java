package au.magg.tabbuso.v1_20_5;

public final class TabDecorationClock {
    private static final long INTERVAL = 200_000_000L;
    private long next;
    private boolean initialized;

    public boolean sample(long now, boolean force) {
        if (!force && initialized && now - next < 0) return false;
        next = now + INTERVAL;
        initialized = true;
        return true;
    }

    public void reset() { initialized = false; }
}
