package au.magg.tabbuso.v1_16_2;

import java.util.Locale;

public final class TabProfile {
    public static final boolean ENABLED = Boolean.getBoolean("tabbuso.profile");
    private static final long WINDOW = 5_000_000_000L;
    private long start;
    private long previous;
    private long frameStart;
    private long collectStart;
    private long elapsedFrames;
    private long intervals;
    private long renderTotal;
    private long renderMax;
    private long collectTotal;
    private long collectCalls;
    private long playerTotal;
    private int playerMin = Integer.MAX_VALUE;
    private int playerMax;
    private long frames;
    private boolean active;

    public void begin(long now) {
        if (frames == 0) {
            start = now;
        }
        if (previous != 0 && now > previous) {
            elapsedFrames += now - previous;
            intervals++;
        }
        previous = now;
        frameStart = now;
        active = true;
    }

    public void collectBegin(long now) {
        if (active) {
            collectStart = now;
        }
    }

    public void collectEnd(long now, int count) {
        if (!active || collectStart == 0) {
            return;
        }
        collectTotal += now - collectStart;
        collectStart = 0;
        collectCalls++;
        playerTotal += count;
        playerMin = Math.min(playerMin, count);
        playerMax = Math.max(playerMax, count);
    }

    public String end(long now) {
        if (!active) {
            return null;
        }
        active = false;
        collectStart = 0;
        long duration = now - frameStart;
        renderTotal += duration;
        renderMax = Math.max(renderMax, duration);
        frames++;
        if (now - start >= WINDOW) {
            return report(false);
        }
        return null;
    }

    public String close() {
        return report(true);
    }

    private String report(boolean closed) {
        String result = null;
        if (frames > 0 && (!closed || elapsedFrames >= 500_000_000L)) {
            result = String.format(Locale.ROOT,
                "[Tabbuso profile] frames=%d fps=%.1f frame_avg_ms=%.3f tab_cpu_avg_ms=%.3f tab_cpu_max_ms=%.3f collect_avg_ms=%.3f collect_calls=%d players_avg=%.1f players_min=%d players_max=%d",
                frames,
                elapsedFrames == 0 ? 0.0 : 1e9 * intervals / elapsedFrames,
                intervals == 0 ? 0.0 : elapsedFrames / (1e6 * intervals),
                renderTotal / (1e6 * frames), renderMax / 1e6,
                collectCalls == 0 ? 0.0 : collectTotal / (1e6 * collectCalls), collectCalls,
                collectCalls == 0 ? 0.0 : (double) playerTotal / collectCalls,
                collectCalls == 0 ? 0 : playerMin, playerMax);
        }
        start = 0;
        if (closed) {
            previous = 0;
        }
        active = false;
        collectStart = 0;
        elapsedFrames = intervals = renderTotal = renderMax = collectTotal = collectCalls = playerTotal = frames = 0;
        playerMin = Integer.MAX_VALUE;
        playerMax = 0;
        return result;
    }
}
