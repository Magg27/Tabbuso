package au.magg.tabbuso.v1_17_1;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class AdaptiveLayout {
    public record Input(int count, int cellWidth, int screenWidth, int screenHeight, float preferredScale) {
        public Input {
            if (count < 0 || count > TabSettings.MAX_PLAYERS || cellWidth < 1 || screenWidth <= 4 || screenHeight <= 8 || !Float.isFinite(preferredScale) || preferredScale <= 0) throw new IllegalArgumentException("Invalid adaptive layout input");
        }
    }
    public record Text(int width, int headerLines, int footerLines) {
        public Text {
            if (width < 0 || headerLines < 0 || footerLines < 0) throw new IllegalArgumentException("Invalid text dimensions");
        }
    }
    @FunctionalInterface
    public interface Measure { Text measure(int wrapWidth); }
    public record Result(int columns, int rows, float scale, int wrapWidth, int width, int height) {}
    private static final long STABILITY = 500_000_000L;
    private final Map<Integer, Text> measured = new LinkedHashMap<>(128, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Integer, Text> entry) { return size() > 128; }
    };
    private Input lastInput;
    private Result best, held, selected;
    private int pendingColumns = -1;
    private long pendingSince;

    public void reset() {
        lastInput = null;
        measured.clear();
        best = held = selected = null;
        pendingColumns = -1;
    }

    public Result select(Input input, Measure measure, boolean textChanged, long now) {
        if (!input.equals(lastInput) || textChanged || best == null) {
            if (textChanged) measured.clear();
            Measure cached = width -> measured.computeIfAbsent(width, measure::measure);
            best = solve(input, cached, 0);
            held = selected == null || input.count() == 0 || selected.columns() == 0 ? best : solve(input, cached, selected.columns());
            lastInput = input;
        }
        if (selected == null || held.columns() == best.columns() || best.scale() > held.scale() * 1.03f || selected.scale() > held.scale() * 1.001f && best.scale() > held.scale() * 1.001f) {
            return accept(best);
        }
        if (best.scale() <= held.scale() * 1.001f) {
            pendingColumns = -1;
            return selected = held;
        }
        if (pendingColumns != best.columns()) {
            pendingColumns = best.columns();
            pendingSince = now;
        }
        if (now - pendingSince >= STABILITY) return accept(best);
        return selected = held;
    }

    private Result accept(Result result) {
        pendingColumns = -1;
        return selected = held = result;
    }

    public static Result solve(Input input, Measure measure) {
        Objects.requireNonNull(measure);
        return solve(input, measure, 0);
    }

    private static Result solve(Input input, Measure measure, int fixedColumns) {
        float upper = input.preferredScale();
        Result full = fit(input, measure, fixedColumns, upper);
        if (full != null) return full;
        float lower = upper;
        Result best;
        do {
            lower *= 0.5f;
            if (lower == 0) throw new IllegalStateException("Unable to fit adaptive layout");
            best = fit(input, measure, fixedColumns, lower);
        } while (best == null);
        for (int i = 0; i < 24; i++) {
            float middle = lower + (upper - lower) * 0.5f;
            if (middle == lower || middle == upper) break;
            var candidate = fit(input, measure, fixedColumns, middle);
            if (candidate == null) upper = middle;
            else { lower = middle; best = candidate; }
        }
        return best;
    }

    private static int ceil(int n, int d) { return n == 0 ? 0 : 1 + (n - 1) / d; }

    private static Result fit(Input input, Measure measure, int fixedColumns, float scale) {
        long maxWidth = (long)Math.min(Integer.MAX_VALUE, Math.floor((input.screenWidth() - 4.0) / scale));
        long maxHeight = (long)Math.min(Integer.MAX_VALUE, Math.floor((input.screenHeight() - 8.0) / scale));
        if (maxWidth < 3 || maxHeight < 2) return null;
        int wrapWidth = (int)maxWidth - 2;
        Text text = measure.measure(wrapWidth);
        if (text.width() > wrapWidth) return null;
        long overhead = (text.headerLines() == 0 ? 0L : 9L * text.headerLines() + 1) + (input.count() == 0 ? 0 : 1) + 9L * text.footerLines() + 2;
        if (overhead > maxHeight) return null;
        int columns = 0, rows = 0;
        long gridWidth = 0;
        if (input.count() > 0) {
            long maxColumns = Math.min(input.count(), (maxWidth + 3) / (input.cellWidth() + 5L));
            int maxRows = (int)Math.min(input.count(), (maxHeight - overhead) / 9);
            if (maxColumns < 1 || maxRows < 1) return null;
            columns = fixedColumns == 0 ? ceil(input.count(), maxRows) : Math.min(input.count(), fixedColumns);
            rows = ceil(input.count(), columns);
            columns = ceil(input.count(), rows);
            if (columns > maxColumns || rows > maxRows) return null;
            gridWidth = columns * (input.cellWidth() + 5L) - 5;
        }
        int width = (int)(Math.max(gridWidth, text.width()) + 2);
        int height = (int)(overhead + rows * 9L);
        return new Result(columns, rows, scale, wrapWidth, width, height);
    }
}
