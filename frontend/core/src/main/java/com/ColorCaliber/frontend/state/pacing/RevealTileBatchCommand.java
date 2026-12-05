package com.ColorCaliber.frontend.state.pacing;

import com.ColorCaliber.frontend.grid.GridCoord;

import java.util.List;

/**
 * Concrete {@link IntroCueCommand} that reveals a batch of isometric floor tiles
 * with a synthwave pop-in and neon outline pulse.
 */
public class RevealTileBatchCommand implements IntroCueCommand {

    private final List<GridCoord> batch;
    private final boolean triggerAccentFlash;

    public RevealTileBatchCommand(List<GridCoord> batch, boolean triggerAccentFlash) {
        this.batch = batch;
        this.triggerAccentFlash = triggerAccentFlash;
    }

    @Override
    public void execute(LevelPacingController context) {
        context.getGameManager().getGridArena().revealTiles(batch);
        if (triggerAccentFlash) {
            context.getGameManager().getGridArena().triggerStageSynthwaveFlash(0.28f);
        }
    }
}
