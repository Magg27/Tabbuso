package au.magg.tabbuso.core;

public final class Java8Collections {
    private Java8Collections() {}
    public static <T> java.util.List<T> copyOf(java.util.Collection<? extends T> values) {
        java.util.ArrayList<T> copy = new java.util.ArrayList<T>(values.size());
        for (T value : values) copy.add(java.util.Objects.requireNonNull(value));
        return java.util.Collections.unmodifiableList(copy);
    }
    public static String strip(String value) {
        int start=0, end=value.length();
        while (start<end) {
            int c=value.codePointAt(start);
            if (!Character.isWhitespace(c)) break;
            start+=Character.charCount(c);
        }
        while (end>start) {
            int c=value.codePointBefore(end);
            if (!Character.isWhitespace(c)) break;
            end-=Character.charCount(c);
        }
        return value.substring(start,end);
    }
}
