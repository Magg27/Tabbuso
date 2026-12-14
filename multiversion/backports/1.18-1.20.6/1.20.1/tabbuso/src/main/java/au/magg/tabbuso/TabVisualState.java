package au.magg.tabbuso.v1_20_1;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class TabVisualState {
    public record Run(int offset, Object style) {}
    public record Text(String value, List<Run> runs) {
        public Text { runs = List.copyOf(runs); }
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
