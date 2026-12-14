package au.magg.tabbuso.v1_18_1;

import java.util.Objects;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

public record TabPreparedText<T>(TabVisualState.Text key, T value, int width) {
    public static <T> TabPreparedText<T> select(TabPreparedText<T> previous, TabVisualState.Text key, boolean reusable, Supplier<T> make, ToIntFunction<T> measure) {
        Objects.requireNonNull(key);
        if (reusable && previous != null && key.equals(previous.key())) return previous;
        T value = Objects.requireNonNull(make.get());
        return new TabPreparedText<>(key, value, measure.applyAsInt(value));
    }
}
