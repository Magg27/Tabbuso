package au.magg.tabbuso;

public final class TabLayout {
    private int columns;
    private int rows;

    public void compute(int count, int limit) {
        if (count < 0 || count > TabSettings.MAX_PLAYERS) {
            throw new IllegalArgumentException("Invalid player count: " + count);
        }
        if (count == 0) {
            columns = rows = 0;
            return;
        }
        columns = 1 + (count - 1) / Math.max(1, limit);
        rows = 1 + (count - 1) / columns;
    }

    public int columns() { return columns; }
    public int rows() { return rows; }
    public int column(int index) { return index / rows; }
    public int row(int index) { return index % rows; }
}
