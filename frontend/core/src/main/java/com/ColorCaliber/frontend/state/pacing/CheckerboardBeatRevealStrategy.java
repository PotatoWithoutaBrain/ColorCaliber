package com.ColorCaliber.frontend.state.pacing;

import com.ColorCaliber.frontend.grid.GridCoord;
import com.ColorCaliber.frontend.grid.LevelGridPattern;

import java.util.ArrayList;
import java.util.List;

/**
 * Concrete {@link GridRevealStrategy} that lights up the arena in rhythmic
 * synthwave checkerboard bands alternating parity and radial zones.
 */
public class CheckerboardBeatRevealStrategy implements GridRevealStrategy {

    private static final int TARGET_BATCHES = 6;

    @Override
    public List<List<GridCoord>> orderTilesForReveal(LevelGridPattern pattern) {
        int cols = pattern.getCols();
        int rows = pattern.getRows();
        int centerC = cols / 2;
        int centerR = rows / 2;

        List<List<GridCoord>> buckets = new ArrayList<List<GridCoord>>(TARGET_BATCHES);
        for (int i = 0; i < TARGET_BATCHES; i++) {
            buckets.add(new ArrayList<GridCoord>());
        }

        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                int parity = (c + r) & 1; // 0 = even tiles, 1 = odd tiles
                int ring = Math.max(Math.abs(c - centerC), Math.abs(r - centerR));
                int zone = Math.min(2, ring / 3); // 0 = inner, 1 = mid, 2 = outer
                int batchIdx = zone * 2 + parity;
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
