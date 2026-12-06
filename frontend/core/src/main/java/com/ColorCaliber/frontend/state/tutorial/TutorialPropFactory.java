package com.ColorCaliber.frontend.state.tutorial;

import com.ColorCaliber.frontend.grid.ColourGridArena;
import com.ColorCaliber.frontend.grid.GridCell;
import com.ColorCaliber.frontend.manager.GameManager;

/**
 * Factory creating tutorial arena props (waypoints, calibration dummies, practice diamonds)
 * anchored cleanly to isometric grid coordinates.
 */
public final class TutorialPropFactory {

    private TutorialPropFactory() {
    }

    public static TutorialWaypoint createWaypoint(ColourGridArena arena, int col, int row) {
        GridCell cell = arena.getCell(col, row);
        float wx = cell != null ? cell.getIsoX() : GameManager.ARENA_WIDTH * 0.5f;
        float wy = cell != null ? cell.getIsoY() : GameManager.ARENA_HEIGHT * 0.5f;
        return new TutorialWaypoint(wx, wy);
    }

    public static TutorialDummy createDummy(ColourGridArena arena, int col, int row, float maxHp) {
        GridCell cell = arena.getCell(col, row);
        float wx = cell != null ? cell.getIsoX() : GameManager.ARENA_WIDTH * 0.5f;
        float wy = cell != null ? cell.getIsoY() : GameManager.ARENA_HEIGHT * 0.5f;
        return new TutorialDummy(wx, wy - 8f, maxHp);
    }

    public static TutorialDiamond createDiamond(ColourGridArena arena, int col, int row) {
        GridCell cell = arena.getCell(col, row);
        float wx = cell != null ? cell.getIsoX() : GameManager.ARENA_WIDTH * 0.5f;
        float wy = cell != null ? cell.getIsoY() : GameManager.ARENA_HEIGHT * 0.5f;
        return new TutorialDiamond(wx, wy);
    }
}
