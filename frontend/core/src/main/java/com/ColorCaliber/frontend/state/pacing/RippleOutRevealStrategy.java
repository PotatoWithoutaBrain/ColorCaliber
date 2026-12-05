package com.ColorCaliber.frontend.state.pacing;

import com.ColorCaliber.frontend.grid.GridCoord;
import com.ColorCaliber.frontend.grid.LevelGridPattern;

import java.util.ArrayList;
import java.util.List;

/**
 * Concrete {@link GridRevealStrategy} that reveals the isometric arena in
 * concentric rings expanding outward from the center tile.
 */
public class RippleOutRevealStrategy implements GridRevealStrategy {

    private static final int TARGET_BATCHES = 6;

    @Override
    public List<List<GridCoord>> orderTilesForReveal(LevelGridPattern pattern) {
        int cols = pattern.getCols();
        int rows = pattern.getRows();
        float centerC = (cols - 1) * 0.5f;
        float centerR = (rows - 1) * 0.5f;
        float maxDist = (float) Math.sqrt(centerC * centerC + centerR * centerR);

        List<List<GridCoord>> buckets = new ArrayList<List<GridCoord>>(TARGET_BATCHES);
        for (int i = 0; i < TARGET_BATCHES; i++) {
            buckets.add(new ArrayList<GridCoord>());
        }

        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                float dc = c - centerC;
                float dr = r - centerR;
                float dist = (float) Math.sqrt(dc * dc + dr * dr);
                float normalized = maxDist > 0f ? (dist / maxDist) : 0f;
                int batchIdx = Math.min(TARGET_BATCHES - 1, (int) (normalized * TARGET_BATCHES));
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
