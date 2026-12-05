package com.ColorCaliber.frontend.state.pacing;

import com.ColorCaliber.frontend.grid.GridCoord;
import com.ColorCaliber.frontend.grid.LevelGridPattern;

import java.util.List;

/**
 * Strategy pattern interface that partitions a level's floor grid tiles into
 * sequential beat-batches for BPM-synchronized progressive reveal.
 */
public interface GridRevealStrategy {
    /**
     * Orders all tiles of the given grid pattern into sequential batches.
     * Each inner list is revealed together on a single musical beat.
     */
    List<List<GridCoord>> orderTilesForReveal(LevelGridPattern pattern);
}
