package au.magg.tabbench;

public final class Population {
    public static final long PHASE_NANOS = 10_000_000_000L;
    public static final int PHASES = 9;
    private static final int[] COUNTS = {20, 80, 372, 800, 1200, 800, 360, 20, 1};
    private static final String[] PREFIXES = {"", "[Member] ", "[Town] ", "[Nation] ", "[VIP] "};
    public static int phase(long elapsed) { return (int)Math.min(PHASES, Math.max(0, elapsed) / PHASE_NANOS); }
    public static int count(long elapsed) {
        int phase = phase(elapsed);
        if (phase == PHASES) return 1;
        if (phase == 6) return 360 + (int)((Math.max(0L, elapsed) / 500_000_000L) % 20) * 2;
        return COUNTS[phase];
    }
    public static String name(int i) { return PREFIXES[i % PREFIXES.length] + "Test" + (i % 3 == 0 ? "LongName" : "") + Integer.toString(i,36); }
}
