package com.ColorCaliber.frontend.state.pacing;

import com.ColorCaliber.frontend.grid.GridCoord;
import com.ColorCaliber.frontend.grid.LevelGridPattern;

import java.util.ArrayList;
import java.util.List;

/**
 * Concrete {@link GridRevealStrategy} that sweeps diagonally across the isometric
 * stage from the back wall corner toward the front tip.
 */
public class SweepDiagonalRevealStrategy implements GridRevealStrategy {

    private static final int TARGET_BATCHES = 6;

    @Override
    public List<List<GridCoord>> orderTilesForReveal(LevelGridPattern pattern) {
        int cols = pattern.getCols();
        int rows = pattern.getRows();
        int maxSum = Math.max(1, (cols - 1) + (rows - 1));

        List<List<GridCoord>> buckets = new ArrayList<List<GridCoord>>(TARGET_BATCHES);
        for (int i = 0; i < TARGET_BATCHES; i++) {
            buckets.add(new ArrayList<GridCoord>());
        }

        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                // Sweep from back corner (maxSum) toward front corner (0)
                int invertedSum = maxSum - (c + r);
                int batchIdx = Math.min(TARGET_BATCHES - 1, (invertedSum * TARGET_BATCHES) / (maxSum + 1));
                buckets.get(batchIdx).add(new GridCoord(c, r));
            }
        }

        List<List<GridCoord>> nonEmpty = new ArrayList<List<GridCoord>>();
        for (int i = 0; i < buckets.size(); i++) {
            if (!buckets.get(i).isEmpty()) {
                nonEmpty.add(buckets.get(i));
            }
        }
        return nonEmpty;
    }
}
