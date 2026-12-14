package au.magg.tabbuso.v1_14_1;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class TabVisualState {
    public static final class Run {
        private final int offset;
        private final Object style;
        public Run(int offset, Object style) {
            this.offset = offset;
            this.style = style;
        }
        public int offset() { return offset; }
        public Object style() { return style; }
        @Override public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof Run)) return false;
            Run that = (Run)other;
            return offset == that.offset && java.util.Objects.equals(style, that.style);
        }
        @Override public int hashCode() {
            int h = 0;
            h = 31 * h + Integer.hashCode(offset);
            h = 31 * h + java.util.Objects.hashCode(style);
            return h;
        }
        @Override public String toString() { return "Run[" + "offset=" + offset + ", " + "style=" + style + "]"; }
    }
    public static final class Text {
        private final String value;
        private final List<Run> runs;
        public Text(String value, List<Run> runs) {
            runs = Java8Collections.copyOf(runs);
            this.value = value;
            this.runs = runs;
        }
        public String value() { return value; }
        public List<Run> runs() { return runs; }
        @Override public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof Text)) return false;
            Text that = (Text)other;
            return java.util.Objects.equals(value, that.value) && java.util.Objects.equals(runs, that.runs);
        }
        @Override public int hashCode() {
            int h = 0;
            h = 31 * h + java.util.Objects.hashCode(value);
            h = 31 * h + java.util.Objects.hashCode(runs);
            return h;
        }
        @Override public String toString() { return "Text[" + "value=" + value + ", " + "runs=" + runs + "]"; }

    }

    public static final class TextBuilder {
        private final StringBuilder text = new StringBuilder();
        private final ArrayList<Run> runs = new ArrayList<>();
        private Object lastStyle;

        public void append(int codePoint, Object style) {
            if (runs.isEmpty() || !Objects.equals(lastStyle, style)) {
                runs.add(new Run(text.length(), style));
                lastStyle = style;
            }
            text.appendCodePoint(codePoint);
        }

        public Text finish() { return new Text(text.toString(), runs); }
    }

    private Object previous;

    public boolean changed(Object next, boolean force) {
        Objects.requireNonNull(next);
        boolean different = force || !next.equals(previous);
        if (different) previous = next;
        return different;
    }

    public void clear() { previous = null; }
}
