package au.magg.tabbuso.v1_16_2;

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

    public void computeColumns(int count, int requestedColumns) {
        if (count < 0 || count > TabSettings.MAX_PLAYERS || (count > 0 && requestedColumns < 1)) throw new IllegalArgumentException("Invalid adaptive layout");
        if (count == 0) { columns = rows = 0; return; }
        rows = 1 + (count - 1) / Math.min(count, requestedColumns);
        columns = 1 + (count - 1) / rows;
    }

    public int columns() { return columns; }
    public int rows() { return rows; }
    public int column(int index) { return index / rows; }
    public int row(int index) { return index % rows; }
}
