package au.magg.tabbuso.v1_14_2;

import java.util.Locale;
import java.util.function.Consumer;

public final class TabRenderBenchmark {
    public enum Mode { FULL, NO_NAMES, NO_NAME_SHADOW, NO_HEADS, NO_LATENCY, NO_ROW_BACKGROUNDS, NO_DRAW }

    private static final Mode[] PHASES = {Mode.FULL, Mode.NO_NAMES, Mode.NO_NAME_SHADOW, Mode.NO_HEADS, Mode.NO_LATENCY, Mode.NO_ROW_BACKGROUNDS, Mode.NO_DRAW, Mode.FULL};
    private static final long WARM = 2_000_000_000L;
    private static final long PHASE = 7_000_000_000L;
    private final boolean enabled;
    private final Consumer<String> log;
    private int phase;
    private boolean started, finished, sampling, pending;
    private long start, previous, drawStart;
    private long intervals, intervalTotal, frames, drawTotal, drawMax, playerTotal;
    private int players;

    public TabRenderBenchmark(boolean enabled, Consumer<String> log) {
        this.enabled = enabled;
        this.log = log;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Mode begin(long now, int count) {
        if (!enabled || finished) return Mode.FULL;
        if (!started) {
            started = true;
            start = now;
            announce();
        } else if (now - start >= PHASE) {
            report();
            phase++;
            resetCounters();
            if (phase == PHASES.length) {
                finished = true;
                log.accept("[Tabbuso benchmark] complete");
                return Mode.FULL;
            }
            start = now;
            announce();
        }
        sampling = now - start >= WARM;
        if (sampling && previous >= start + WARM && now > previous) {
            intervals++;
            intervalTotal += now - previous;
        }
        previous = now;
        drawStart = now;
        players = count;
        pending = true;
        return PHASES[phase];
    }

    public void end(long now) {
        if (!pending) return;
        pending = false;
        if (!sampling) return;
        long duration = Math.max(0, now - drawStart);
        frames++;
        drawTotal += duration;
        drawMax = Math.max(drawMax, duration);
        playerTotal += players;
    }

    public void interrupt() {
        if (!started || finished) return;
        log.accept("[Tabbuso benchmark] interrupted; hold tab continuously to restart");
        started = false;
        phase = 0;
        resetCounters();
    }

    private void resetCounters() {
        previous = drawStart = intervals = intervalTotal = frames = drawTotal = drawMax = playerTotal = 0;
        sampling = pending = false;
    }

    private void announce() {
        log.accept(String.format(Locale.ROOT, "[Tabbuso benchmark] phase=%d/%d mode=%s warmup_s=2 sample_s=5", phase + 1, PHASES.length, PHASES[phase]));
    }

    private void report() {
        log.accept(String.format(Locale.ROOT,
            "[Tabbuso benchmark] result phase=%d mode=%s frames=%d fps=%.2f frame_ms=%.4f draw_cpu_ms=%.4f draw_max_ms=%.4f players_avg=%.1f",
            phase + 1, PHASES[phase], frames,
            intervalTotal == 0 ? 0.0 : intervals * 1e9 / intervalTotal,
            intervals == 0 ? 0.0 : intervalTotal / (1e6 * intervals),
            frames == 0 ? 0.0 : drawTotal / (1e6 * frames), drawMax / 1e6,
            frames == 0 ? 0.0 : (double) playerTotal / frames));
    }
}
