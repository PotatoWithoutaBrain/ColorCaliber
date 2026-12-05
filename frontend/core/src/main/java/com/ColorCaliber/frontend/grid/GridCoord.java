package com.ColorCaliber.frontend.grid;

/**
 * Immutable grid coordinate (col, row) on the isometric arena floor.
 */
public final class GridCoord {
    private final int col;
    private final int row;

    public GridCoord(int col, int row) {
        this.col = col;
        this.row = row;
    }

    public int getCol() {
        return col;
    }

    public int getRow() {
        return row;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof GridCoord)) return false;
        GridCoord other = (GridCoord) o;
        return col == other.col && row == other.row;
    }

    @Override
    public int hashCode() {
        return 31 * col + row;
    }

    @Override
    public String toString() {
        return "(" + col + "," + row + ")";
    }
}
