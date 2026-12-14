package au.magg.tabbuso.v1_16_1;

import java.util.Objects;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

public final class TabPreparedText<T> {
    private final TabVisualState.Text key;
    private final T value;
    private final int width;
    public TabPreparedText(TabVisualState.Text key, T value, int width) {
        this.key = key;
        this.value = value;
        this.width = width;
    }
    public TabVisualState.Text key() { return key; }
    public T value() { return value; }
    public int width() { return width; }
    @Override public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof TabPreparedText)) return false;
        TabPreparedText<?> that = (TabPreparedText<?>)other;
        return java.util.Objects.equals(key, that.key) && java.util.Objects.equals(value, that.value) && width == that.width;
    }
    @Override public int hashCode() {
        int h = 0;
        h = 31 * h + java.util.Objects.hashCode(key);
        h = 31 * h + java.util.Objects.hashCode(value);
        h = 31 * h + Integer.hashCode(width);
        return h;
    }
    @Override public String toString() { return "TabPreparedText[" + "key=" + key + ", " + "value=" + value + ", " + "width=" + width + "]"; }

    public static <T> TabPreparedText<T> select(TabPreparedText<T> previous, TabVisualState.Text key, boolean reusable, Supplier<T> make, ToIntFunction<T> measure) {
        Objects.requireNonNull(key);
        if (reusable && previous != null && key.equals(previous.key())) return previous;
        T value = Objects.requireNonNull(make.get());
        return new TabPreparedText<>(key, value, measure.applyAsInt(value));
    }
}
