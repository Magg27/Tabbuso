package au.magg.tabbuso;

public final class PopulationStress {
    public static final int PHASE_SECONDS = 10;
    public static final int PHASES = 9;
    private static final int[] COUNTS = {20, 80, 372, 800, 1200, 800, 372, 20, 1};
    private static final String[] PREFIXES = {"", "[Member] ", "[Town] ", "[Nation] ", "[VIP] "};
    private PopulationStress() {}
    public static int phase(long elapsed) {
        return (int)Math.min(PHASES, Math.max(0L, elapsed) / (PHASE_SECONDS * 1_000_000_000L));
    }
    public static int count(long elapsed) {
        int phase = phase(elapsed);
        if (phase == PHASES) return 1;
        if (phase == 6) return 360 + (int)((Math.max(0L, elapsed) / 500_000_000L) % 20) * 2;
        return COUNTS[phase];
    }
    public static String name(int index) {
        return PREFIXES[index % PREFIXES.length] + "Test" + (index % 3 == 0 ? "LongName" : "") + Integer.toString(index, 36);
    }
}
