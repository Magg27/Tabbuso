package au.magg.tabbuso.v1_16_4;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class AdaptiveLayout {
    public static final class Input {
        private final int count;
        private final int cellWidth;
        private final int screenWidth;
        private final int screenHeight;
        private final float preferredScale;
        public Input(int count, int cellWidth, int screenWidth, int screenHeight, float preferredScale) {
            if (count < 0 || count > TabSettings.MAX_PLAYERS || cellWidth < 1 || screenWidth <= 4 || screenHeight <= 8 || !Float.isFinite(preferredScale) || preferredScale <= 0) throw new IllegalArgumentException("Invalid adaptive layout input");
            this.count = count;
            this.cellWidth = cellWidth;
            this.screenWidth = screenWidth;
            this.screenHeight = screenHeight;
            this.preferredScale = preferredScale;
        }
        public int count() { return count; }
        public int cellWidth() { return cellWidth; }
        public int screenWidth() { return screenWidth; }
        public int screenHeight() { return screenHeight; }
        public float preferredScale() { return preferredScale; }
        @Override public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof Input)) return false;
            Input that = (Input)other;
            return count == that.count && cellWidth == that.cellWidth && screenWidth == that.screenWidth && screenHeight == that.screenHeight && Float.compare(preferredScale, that.preferredScale) == 0;
        }
        @Override public int hashCode() {
            int h = 0;
            h = 31 * h + Integer.hashCode(count);
            h = 31 * h + Integer.hashCode(cellWidth);
            h = 31 * h + Integer.hashCode(screenWidth);
            h = 31 * h + Integer.hashCode(screenHeight);
            h = 31 * h + Float.hashCode(preferredScale);
            return h;
        }
        @Override public String toString() { return "Input[" + "count=" + count + ", " + "cellWidth=" + cellWidth + ", " + "screenWidth=" + screenWidth + ", " + "screenHeight=" + screenHeight + ", " + "preferredScale=" + preferredScale + "]"; }

    }
    public static final class Text {
        private final int width;
        private final int headerLines;
        private final int footerLines;
        public Text(int width, int headerLines, int footerLines) {
            if (width < 0 || headerLines < 0 || footerLines < 0) throw new IllegalArgumentException("Invalid text dimensions");
            this.width = width;
            this.headerLines = headerLines;
            this.footerLines = footerLines;
        }
        public int width() { return width; }
        public int headerLines() { return headerLines; }
        public int footerLines() { return footerLines; }
        @Override public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof Text)) return false;
            Text that = (Text)other;
            return width == that.width && headerLines == that.headerLines && footerLines == that.footerLines;
        }
        @Override public int hashCode() {
            int h = 0;
            h = 31 * h + Integer.hashCode(width);
            h = 31 * h + Integer.hashCode(headerLines);
            h = 31 * h + Integer.hashCode(footerLines);
            return h;
        }
        @Override public String toString() { return "Text[" + "width=" + width + ", " + "headerLines=" + headerLines + ", " + "footerLines=" + footerLines + "]"; }

    }
    @FunctionalInterface
    public interface Measure { Text measure(int wrapWidth); }
    public static final class Result {
        private final int columns;
        private final int rows;
        private final float scale;
        private final int wrapWidth;
        private final int width;
        private final int height;
        public Result(int columns, int rows, float scale, int wrapWidth, int width, int height) {
            this.columns = columns;
            this.rows = rows;
            this.scale = scale;
            this.wrapWidth = wrapWidth;
            this.width = width;
            this.height = height;
        }
        public int columns() { return columns; }
        public int rows() { return rows; }
        public float scale() { return scale; }
        public int wrapWidth() { return wrapWidth; }
        public int width() { return width; }
        public int height() { return height; }
        @Override public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof Result)) return false;
            Result that = (Result)other;
            return columns == that.columns && rows == that.rows && Float.compare(scale, that.scale) == 0 && wrapWidth == that.wrapWidth && width == that.width && height == that.height;
        }
        @Override public int hashCode() {
            int h = 0;
            h = 31 * h + Integer.hashCode(columns);
            h = 31 * h + Integer.hashCode(rows);
            h = 31 * h + Float.hashCode(scale);
            h = 31 * h + Integer.hashCode(wrapWidth);
            h = 31 * h + Integer.hashCode(width);
            h = 31 * h + Integer.hashCode(height);
            return h;
        }
        @Override public String toString() { return "Result[" + "columns=" + columns + ", " + "rows=" + rows + ", " + "scale=" + scale + ", " + "wrapWidth=" + wrapWidth + ", " + "width=" + width + ", " + "height=" + height + "]"; }
    }
    private static final long STABILITY = 500_000_000L;
    private final Map<Integer, Text> measured = new LinkedHashMap<Integer, Text>(128, 0.75f, true) {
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
            Result candidate = fit(input, measure, fixedColumns, middle);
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
