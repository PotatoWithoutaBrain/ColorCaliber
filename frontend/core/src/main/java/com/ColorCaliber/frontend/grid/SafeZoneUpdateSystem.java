package com.ColorCaliber.frontend.grid;

import com.badlogic.gdx.math.MathUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Dynamic safe-zone lifecycle manager for Levels 3 to 5.
 * Pops green safe-zone clusters in and out on a random 3.0 to 5.0-second cycle:
 * active neon-green -> brief red/pink fade warning -> relocates to a random 2x2 cluster
 * elsewhere on the arena -> flashes neon-green to alert Tian.
 */
public class SafeZoneUpdateSystem {

    private static final float MIN_HOLD_SECONDS = 3.0f;
    private static final float MAX_HOLD_SECONDS = 5.0f;
    private static final float FADE_WARNING_SECONDS = 0.85f;
    private static final int CLUSTER_COUNT = 2;

    private static class DynamicCluster {
        int startCol;
        int startRow;
        float timer;
        boolean fadingOut;
    }

    private final List<DynamicCluster> clusters = new ArrayList<DynamicCluster>();
    private boolean active = false;

    public void reset() {
        clusters.clear();
        active = false;
    }

    public void configureForRound(ColourGridArena arena, int roundNumber) {
        clusters.clear();
        active = (roundNumber >= 3);
        if (!active) {
            return;
        }

        // Clear any static green tiles first so Levels 3..5 use dynamic pop-in safe zones
        for (int c = 0; c < arena.getCols(); c++) {
            for (int r = 0; r < arena.getRows(); r++) {
                GridCell cell = arena.getCell(c, r);
                if (cell != null && cell.getBaseType() == GridType.GREEN) {
                    cell.setPatternType(GridType.NORMAL);
                }
            }
        }

        for (int i = 0; i < CLUSTER_COUNT; i++) {
            DynamicCluster cluster = new DynamicCluster();
            relocateCluster(arena, cluster);
            cluster.timer = MathUtils.random(MIN_HOLD_SECONDS, MAX_HOLD_SECONDS);
            cluster.fadingOut = false;
            clusters.add(cluster);
        }
    }

    public void update(float delta, ColourGridArena arena) {
        if (!active) {
            return;
        }
        for (int i = 0; i < clusters.size(); i++) {
            DynamicCluster cluster = clusters.get(i);
            cluster.timer -= delta;

            if (!cluster.fadingOut) {
                if (cluster.timer <= 0f) {
                    cluster.fadingOut = true;
                    cluster.timer = FADE_WARNING_SECONDS;
                }
            } else {
                // Pulse faded zone red/pink inert warning before relocating
                boolean pulseRed = ((int) (cluster.timer * 10f) % 2 == 0);
                setClusterCurrentType(arena, cluster, pulseRed ? GridType.PINK : GridType.LIGHT_PINK);

                if (cluster.timer <= 0f) {
                    clearCluster(arena, cluster);
                    relocateCluster(arena, cluster);
                    cluster.fadingOut = false;
                    cluster.timer = MathUtils.random(MIN_HOLD_SECONDS, MAX_HOLD_SECONDS);
                }
            }
        }
    }

    private void clearCluster(ColourGridArena arena, DynamicCluster cluster) {
        for (int dc = 0; dc < 2; dc++) {
            for (int dr = 0; dr < 2; dr++) {
                GridCell cell = arena.getCell(cluster.startCol + dc, cluster.startRow + dr);
                if (cell != null && cell.getBaseType() == GridType.GREEN) {
                    cell.setPatternType(GridType.NORMAL);
                }
            }
        }
    }

    private void setClusterCurrentType(ColourGridArena arena, DynamicCluster cluster, GridType visualType) {
        for (int dc = 0; dc < 2; dc++) {
            for (int dr = 0; dr < 2; dr++) {
                GridCell cell = arena.getCell(cluster.startCol + dc, cluster.startRow + dr);
                if (cell != null && cell.getBaseType() == GridType.GREEN) {
                    cell.setCurrentType(visualType);
                }
            }
        }
    }

    private void relocateCluster(ColourGridArena arena, DynamicCluster cluster) {
        int maxStartCol = arena.getCols() - 3;
        int maxStartRow = arena.getRows() - 3;

        for (int attempt = 0; attempt < 60; attempt++) {
            int sc = MathUtils.random(1, maxStartCol);
            int sr = MathUtils.random(1, maxStartRow);
            if (isClusterSpaceFree(arena, sc, sr)) {
                cluster.startCol = sc;
                cluster.startRow = sr;
                applyNewGreenCluster(arena, sc, sr);
                return;
            }
        }
        // Fallback position
        cluster.startCol = 2;
        cluster.startRow = 2;
        applyNewGreenCluster(arena, 2, 2);
    }

    private boolean isClusterSpaceFree(ColourGridArena arena, int sc, int sr) {
        for (int dc = 0; dc < 2; dc++) {
            for (int dr = 0; dr < 2; dr++) {
                GridCell cell = arena.getCell(sc + dc, sr + dr);
                if (cell == null || cell.getBaseType() != GridType.NORMAL) {
                    return false;
                }
            }
        }
        return true;
    }

    private void applyNewGreenCluster(ColourGridArena arena, int sc, int sr) {
        for (int dc = 0; dc < 2; dc++) {
            for (int dr = 0; dr < 2; dr++) {
                GridCell cell = arena.getCell(sc + dc, sr + dr);
                if (cell != null) {
                    cell.setPatternType(GridType.GREEN);
                    cell.triggerSynthwavePulse(0.60f);
                }
            }
        }
    }

    public boolean isActive() {
        return active;
    }
}
