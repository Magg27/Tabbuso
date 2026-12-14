package au.magg.tabbuso.v1_20_2;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class TabDirtyPlan {
    public record Range(int first, int end) {}
    public record Plan(boolean full, int changed, int total, List<Range> ranges) {}

    private TabDirtyPlan() {}

    public static Plan compare(Object previousGeometry, List<?> previous, Object geometry, List<?> next, int rows, boolean force) {
        int total = Math.max(previous.size(), next.size());
        if (force || !Objects.equals(previousGeometry, geometry) || rows <= 0) return new Plan(true, total, total, List.of());
        int changed = 0;
        var ranges = new ArrayList<Range>();
        int first = -1;
        for (int i = 0; i < total; i++) {
            boolean dirty = i >= previous.size() || i >= next.size() || !Objects.equals(previous.get(i), next.get(i));
            if (first >= 0 && (!dirty || i % rows == 0)) {
                ranges.add(new Range(first, i));
                first = -1;
            }
            if (dirty) {
                changed++;
                if (first < 0) first = i;
            }
        }
        if (first >= 0) ranges.add(new Range(first, total));
        boolean full = changed > 0 && ((long)changed * 2 >= total || ranges.size() > 32);
        return new Plan(full, changed, total, full ? List.of() : List.copyOf(ranges));
    }
}
