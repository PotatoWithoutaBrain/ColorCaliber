package com.ColorCaliber.frontend.grid;

/**
 * Read-only snapshot/descriptor of a level's isometric floor grid dimensions
 * and metadata, passed to {@link com.ColorCaliber.frontend.state.pacing.GridRevealStrategy}
 * implementations to choreograph beat-synchronized tile reveals.
 */
public class LevelGridPattern {
    private final int roundNumber;
    private final int cols;
    private final int rows;
    private final ColourGridArena arena;

    public LevelGridPattern(int roundNumber, ColourGridArena arena) {
        this.roundNumber = roundNumber;
        this.arena = arena;
        this.cols = arena.getCols();
        this.rows = arena.getRows();
    }

    public int getRoundNumber() {
        return roundNumber;
    }

    public int getCols() {
        return cols;
    }

    public int getRows() {
        return rows;
    }

    public GridType getBaseTypeAt(int col, int row) {
        GridCell cell = arena.getCell(col, row);
        return cell != null ? cell.getBaseType() : GridType.NORMAL;
    }

    public GridType getCurrentTypeAt(int col, int row) {
        GridCell cell = arena.getCell(col, row);
        return cell != null ? cell.getCurrentType() : GridType.NORMAL;
    }
}
