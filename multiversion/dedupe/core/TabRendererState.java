package au.magg.tabbuso.core;

import java.util.List;

public final class TabRendererState {
    private TabRendererState() {}
    public static final class LegacyGridGeometry {
        private final int columns;
        private final int rows;
        private final int cellWidth;
        private final int gridWidth;
        private final int left;
        private final int gridY;
        private final int pingWidth;
        private final float originX;
        private final float originY;
        private final float scale;
        private final boolean drawHeads;
        public LegacyGridGeometry(int columns, int rows, int cellWidth, int gridWidth, int left, int gridY, int pingWidth, float originX, float originY, float scale, boolean drawHeads) { this.columns = columns; this.rows = rows; this.cellWidth = cellWidth; this.gridWidth = gridWidth; this.left = left; this.gridY = gridY; this.pingWidth = pingWidth; this.originX = originX; this.originY = originY; this.scale = scale; this.drawHeads = drawHeads; }
        public int columns() { return columns; }
        public int rows() { return rows; }
        public int cellWidth() { return cellWidth; }
        public int gridWidth() { return gridWidth; }
        public int left() { return left; }
        public int gridY() { return gridY; }
        public int pingWidth() { return pingWidth; }
        public float originX() { return originX; }
        public float originY() { return originY; }
        public float scale() { return scale; }
        public boolean drawHeads() { return drawHeads; }
        @Override public boolean equals(Object other) { if (this == other) return true; if (!(other instanceof LegacyGridGeometry)) return false; LegacyGridGeometry that = (LegacyGridGeometry)other; return columns == that.columns && rows == that.rows && cellWidth == that.cellWidth && gridWidth == that.gridWidth && left == that.left && gridY == that.gridY && pingWidth == that.pingWidth && Float.compare(originX, that.originX) == 0 && Float.compare(originY, that.originY) == 0 && Float.compare(scale, that.scale) == 0 && drawHeads == that.drawHeads; }
        @Override public int hashCode() { return java.util.Objects.hash(columns, rows, cellWidth, gridWidth, left, gridY, pingWidth, originX, originY, scale, drawHeads); }
        @Override public String toString() { return "GridGeometry[" + "columns=" + columns + ", " + "rows=" + rows + ", " + "cellWidth=" + cellWidth + ", " + "gridWidth=" + gridWidth + ", " + "left=" + left + ", " + "gridY=" + gridY + ", " + "pingWidth=" + pingWidth + ", " + "originX=" + originX + ", " + "originY=" + originY + ", " + "scale=" + scale + ", " + "drawHeads=" + drawHeads + "]"; }
    }
    public static final class LegacyVisualRow {
        private final Object entry;
        private final TabVisualState.Text name;
        private final int nameWidth;
        private final TabVisualState.Text score;
        private final int scoreWidth;
        private final Object skin;
        private final int color;
        private final int latency;
        public LegacyVisualRow(Object entry, TabVisualState.Text name, int nameWidth, TabVisualState.Text score, int scoreWidth, Object skin, int color, int latency) { this.entry = entry; this.name = name; this.nameWidth = nameWidth; this.score = score; this.scoreWidth = scoreWidth; this.skin = skin; this.color = color; this.latency = latency; }
        public Object entry() { return entry; }
        public TabVisualState.Text name() { return name; }
        public int nameWidth() { return nameWidth; }
        public TabVisualState.Text score() { return score; }
        public int scoreWidth() { return scoreWidth; }
        public Object skin() { return skin; }
        public int color() { return color; }
        public int latency() { return latency; }
        @Override public boolean equals(Object other) { if (this == other) return true; if (!(other instanceof LegacyVisualRow)) return false; LegacyVisualRow that = (LegacyVisualRow)other; return java.util.Objects.equals(entry, that.entry) && java.util.Objects.equals(name, that.name) && nameWidth == that.nameWidth && java.util.Objects.equals(score, that.score) && scoreWidth == that.scoreWidth && java.util.Objects.equals(skin, that.skin) && color == that.color && latency == that.latency; }
        @Override public int hashCode() { return java.util.Objects.hash(entry, name, nameWidth, score, scoreWidth, skin, color, latency); }
        @Override public String toString() { return "VisualRow[" + "entry=" + entry + ", " + "name=" + name + ", " + "nameWidth=" + nameWidth + ", " + "score=" + score + ", " + "scoreWidth=" + scoreWidth + ", " + "skin=" + skin + ", " + "color=" + color + ", " + "latency=" + latency + "]"; }
    }
    public static final class LegacyVisualFrame {
        private final LegacyGridGeometry geometry;
        private final List<LegacyVisualRow> players;
        public LegacyVisualFrame(LegacyGridGeometry geometry, List<LegacyVisualRow> players) { this.geometry = geometry; this.players = players; }
        public LegacyGridGeometry geometry() { return geometry; }
        public List<LegacyVisualRow> players() { return players; }
        @Override public boolean equals(Object other) { if (this == other) return true; if (!(other instanceof LegacyVisualFrame)) return false; LegacyVisualFrame that = (LegacyVisualFrame)other; return java.util.Objects.equals(geometry, that.geometry) && java.util.Objects.equals(players, that.players); }
        @Override public int hashCode() { return java.util.Objects.hash(geometry, players); }
        @Override public String toString() { return "VisualFrame[" + "geometry=" + geometry + ", " + "players=" + players + "]"; }
    }
    public static final class GridGeometry {
        private final int columns;
        private final int rows;
        private final int cellWidth;
        private final int gridWidth;
        private final int left;
        private final int gridY;
        private final int pingWidth;
        private final float originX;
        private final float originY;
        private final float scale;
        private final boolean drawHeads;
        public GridGeometry(int columns, int rows, int cellWidth, int gridWidth, int left, int gridY, int pingWidth, float originX, float originY, float scale, boolean drawHeads) { this.columns = columns; this.rows = rows; this.cellWidth = cellWidth; this.gridWidth = gridWidth; this.left = left; this.gridY = gridY; this.pingWidth = pingWidth; this.originX = originX; this.originY = originY; this.scale = scale; this.drawHeads = drawHeads; }
        public int columns() { return columns; }
        public int rows() { return rows; }
        public int cellWidth() { return cellWidth; }
        public int gridWidth() { return gridWidth; }
        public int left() { return left; }
        public int gridY() { return gridY; }
        public int pingWidth() { return pingWidth; }
        public float originX() { return originX; }
        public float originY() { return originY; }
        public float scale() { return scale; }
        public boolean drawHeads() { return drawHeads; }
        @Override public boolean equals(Object other) { if (this == other) return true; if (!(other instanceof GridGeometry)) return false; GridGeometry that = (GridGeometry)other; return columns == that.columns && rows == that.rows && cellWidth == that.cellWidth && gridWidth == that.gridWidth && left == that.left && gridY == that.gridY && pingWidth == that.pingWidth && Float.compare(originX, that.originX) == 0 && Float.compare(originY, that.originY) == 0 && Float.compare(scale, that.scale) == 0 && drawHeads == that.drawHeads; }
        @Override public int hashCode() {
            int h = columns;
            h = 31 * h + rows;
            h = 31 * h + cellWidth;
            h = 31 * h + gridWidth;
            h = 31 * h + left;
            h = 31 * h + gridY;
            h = 31 * h + pingWidth;
            h = 31 * h + Float.hashCode(originX);
            h = 31 * h + Float.hashCode(originY);
            h = 31 * h + Float.hashCode(scale);
            h = 31 * h + Boolean.hashCode(drawHeads);
            return h;
        }
        @Override public String toString() { return "GridGeometry[" + "columns=" + columns + ", " + "rows=" + rows + ", " + "cellWidth=" + cellWidth + ", " + "gridWidth=" + gridWidth + ", " + "left=" + left + ", " + "gridY=" + gridY + ", " + "pingWidth=" + pingWidth + ", " + "originX=" + originX + ", " + "originY=" + originY + ", " + "scale=" + scale + ", " + "drawHeads=" + drawHeads + "]"; }
    }
    public static final class VisualRow {
        private final Object entry;
        private final TabVisualState.Text name;
        private final int nameWidth;
        private final TabVisualState.Text score;
        private final int scoreWidth;
        private final Object skin;
        private final int color;
        private final int latency;
        public VisualRow(Object entry, TabVisualState.Text name, int nameWidth, TabVisualState.Text score, int scoreWidth, Object skin, int color, int latency) { this.entry = entry; this.name = name; this.nameWidth = nameWidth; this.score = score; this.scoreWidth = scoreWidth; this.skin = skin; this.color = color; this.latency = latency; }
        public Object entry() { return entry; }
        public TabVisualState.Text name() { return name; }
        public int nameWidth() { return nameWidth; }
        public TabVisualState.Text score() { return score; }
        public int scoreWidth() { return scoreWidth; }
        public Object skin() { return skin; }
        public int color() { return color; }
        public int latency() { return latency; }
        @Override public boolean equals(Object other) { if (this == other) return true; if (!(other instanceof VisualRow)) return false; VisualRow that = (VisualRow)other; return java.util.Objects.equals(entry, that.entry) && java.util.Objects.equals(name, that.name) && nameWidth == that.nameWidth && java.util.Objects.equals(score, that.score) && scoreWidth == that.scoreWidth && java.util.Objects.equals(skin, that.skin) && color == that.color && latency == that.latency; }
        @Override public int hashCode() {
            int h = java.util.Objects.hashCode(entry);
            h = 31 * h + java.util.Objects.hashCode(name);
            h = 31 * h + nameWidth;
            h = 31 * h + java.util.Objects.hashCode(score);
            h = 31 * h + scoreWidth;
            h = 31 * h + java.util.Objects.hashCode(skin);
            h = 31 * h + color;
            h = 31 * h + latency;
            return h;
        }
        @Override public String toString() { return "VisualRow[" + "entry=" + entry + ", " + "name=" + name + ", " + "nameWidth=" + nameWidth + ", " + "score=" + score + ", " + "scoreWidth=" + scoreWidth + ", " + "skin=" + skin + ", " + "color=" + color + ", " + "latency=" + latency + "]"; }
    }
    public static final class VisualFrame {
        private final GridGeometry geometry;
        private final List<VisualRow> players;
        public VisualFrame(GridGeometry geometry, List<VisualRow> players) { this.geometry = geometry; this.players = players; }
        public GridGeometry geometry() { return geometry; }
        public List<VisualRow> players() { return players; }
        @Override public boolean equals(Object other) { if (this == other) return true; if (!(other instanceof VisualFrame)) return false; VisualFrame that = (VisualFrame)other; return java.util.Objects.equals(geometry, that.geometry) && java.util.Objects.equals(players, that.players); }
        @Override public int hashCode() {
            int h = java.util.Objects.hashCode(geometry);
            h = 31 * h + java.util.Objects.hashCode(players);
            return h;
        }
        @Override public String toString() { return "VisualFrame[" + "geometry=" + geometry + ", " + "players=" + players + "]"; }
    }
}
