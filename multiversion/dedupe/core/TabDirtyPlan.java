package au.magg.tabbuso.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class TabDirtyPlan {
    public static final class Range {
        private final int first;
        private final int end;
        public Range(int first, int end) {
            this.first = first;
            this.end = end;
        }
        public int first() { return first; }
        public int end() { return end; }
        @Override public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof Range)) return false;
            Range that = (Range)other;
            return first == that.first && end == that.end;
        }
        @Override public int hashCode() {
            int h = 0;
            h = 31 * h + Integer.hashCode(first);
            h = 31 * h + Integer.hashCode(end);
            return h;
        }
        @Override public String toString() { return "Range[" + "first=" + first + ", " + "end=" + end + "]"; }
    }
    public static final class Plan {
        private final boolean full;
        private final int changed;
        private final int total;
        private final List<Range> ranges;
        public Plan(boolean full, int changed, int total, List<Range> ranges) {
            this.full = full;
            this.changed = changed;
            this.total = total;
            this.ranges = ranges;
        }
        public boolean full() { return full; }
        public int changed() { return changed; }
        public int total() { return total; }
        public List<Range> ranges() { return ranges; }
        @Override public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof Plan)) return false;
            Plan that = (Plan)other;
            return full == that.full && changed == that.changed && total == that.total && java.util.Objects.equals(ranges, that.ranges);
        }
        @Override public int hashCode() {
            int h = 0;
            h = 31 * h + Boolean.hashCode(full);
            h = 31 * h + Integer.hashCode(changed);
            h = 31 * h + Integer.hashCode(total);
            h = 31 * h + java.util.Objects.hashCode(ranges);
            return h;
        }
        @Override public String toString() { return "Plan[" + "full=" + full + ", " + "changed=" + changed + ", " + "total=" + total + ", " + "ranges=" + ranges + "]"; }
    }

    private TabDirtyPlan() {}

    public static Plan compare(Object previousGeometry, List<?> previous, Object geometry, List<?> next, int rows, boolean force) {
        int total = Math.max(previous.size(), next.size());
        if (force || !Objects.equals(previousGeometry, geometry) || rows <= 0) return new Plan(true, total, total, java.util.Collections.emptyList());
        int changed = 0;
        ArrayList<Range> ranges = new ArrayList<Range>();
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
        return new Plan(full, changed, total, full ? java.util.Collections.emptyList() : java.util.Collections.unmodifiableList(new ArrayList<Range>(ranges)));
    }
}
