package com.ColorCaliber.frontend.grid;

import com.ColorCaliber.frontend.entity.Player;
import com.ColorCaliber.frontend.manager.AudioManager;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

/**
 * Spawns and manages the glowing Teal "Life" Tile on the isometric arena floor.
 * - Strict 6.0-second interval when no Teal Life Tile is currently active.
 * - Strict max cap of 1 active Teal Life Tile on the field at any time.
 * - Spawns only on walkable, active, non-hazardous, non-diamond NORMAL tiles.
 * - Touching the tile restores half a heart (1 life unit) and emits pooled rising teal cross particles.
 */
public class TealLifeTileSpawner {

    public static final float SPAWN_INTERVAL_SECONDS = 6.0f;
    private static final int PARTICLE_POOL_SIZE = 24;

    private static class TealCrossParticle {
        boolean active;
        float x;
        float y;
        float vx;
        float vy;
        float life;
        float maxLife;
        float size;
    }

    private final TealCrossParticle[] particlePool;
    private GridCell activeLifeCell;
    private float spawnTimer;
    private boolean spawningEnabled;

    public TealLifeTileSpawner() {
        this.particlePool = new TealCrossParticle[PARTICLE_POOL_SIZE];
        for (int i = 0; i < PARTICLE_POOL_SIZE; i++) {
            this.particlePool[i] = new TealCrossParticle();
        }
        this.activeLifeCell = null;
        this.spawnTimer = SPAWN_INTERVAL_SECONDS;
        this.spawningEnabled = false;
    }

    public void reset(boolean enableSpawning) {
        clearActiveTile();
        this.spawnTimer = SPAWN_INTERVAL_SECONDS;
        this.spawningEnabled = enableSpawning;
        for (int i = 0; i < PARTICLE_POOL_SIZE; i++) {
            particlePool[i].active = false;
        }
    }

    public void setSpawningEnabled(boolean enabled) {
        this.spawningEnabled = enabled;
    }

    public void clearActiveTile() {
        if (activeLifeCell != null) {
            if (activeLifeCell.getBaseType() == GridType.TEAL_HUB) {
                activeLifeCell.setPatternType(GridType.NORMAL);
            }
            activeLifeCell = null;
        }
    }

    /**
     * Spawns a single Teal Life Tile at a specific coordinate (used by HealthTileTutorialStep).
     */
    public boolean spawnAt(ColourGridArena arena, int col, int row) {
        clearActiveTile();
        GridCell cell = arena.getCell(col, row);
        if (cell == null) {
            return false;
        }
        cell.setPatternType(GridType.TEAL_HUB);
        cell.triggerSynthwavePulse(0.5f);
        this.activeLifeCell = cell;
        this.spawnTimer = SPAWN_INTERVAL_SECONDS;
        return true;
    }

    /**
     * Updates the 6-second spawn timer, checks for player collection, and updates rising cross particles.
     *
     * @return true if the player collected the Teal Life Tile on this frame
     */
    public boolean update(float delta, ColourGridArena arena, Player player) {
        updateParticles(delta);

        // If the tile was somehow overwritten, clear our reference
        if (activeLifeCell != null && activeLifeCell.getBaseType() != GridType.TEAL_HUB) {
            activeLifeCell = null;
        }

        // Strict cap of 1 active tile: only count down when no tile is on the field
        if (spawningEnabled && activeLifeCell == null) {
            spawnTimer -= delta;
            if (spawnTimer <= 0f) {
                if (spawnRandomWalkable(arena, player)) {
                    spawnTimer = SPAWN_INTERVAL_SECONDS;
                } else {
                    spawnTimer = 0.5f;
                }
            }
        }

        if (activeLifeCell != null && player != null) {
            GridCell feetCell = arena.getCellAt(player.getCenterX(), player.getY() + 4f);
            if (feetCell == activeLifeCell) {
                float px = activeLifeCell.getIsoX();
                float py = activeLifeCell.getIsoY();
                clearActiveTile();
                spawnTimer = SPAWN_INTERVAL_SECONDS;

                player.restoreHalfHeart();
                AudioManager.getInstance().playBluePointCollectSound();
                emitTealCrossParticles(px, py);
                return true;
            }
        }
        return false;
    }

    private boolean spawnRandomWalkable(ColourGridArena arena, Player player) {
        int cols = arena.getCols();
        int rows = arena.getRows();
        GridCell playerCell = (player != null) ? arena.getCellAt(player.getCenterX(), player.getY() + 4f) : null;

        for (int attempt = 0; attempt < 120; attempt++) {
            int c = MathUtils.random(1, cols - 2);
            int r = MathUtils.random(1, rows - 2);
            GridCell candidate = arena.getCell(c, r);
            if (!isEligibleSpawnCell(candidate, playerCell)) {
                continue;
            }
            candidate.setPatternType(GridType.TEAL_HUB);
            candidate.triggerSynthwavePulse(0.55f);
            this.activeLifeCell = candidate;
            return true;
        }
        return false;
    }

    private boolean isEligibleSpawnCell(GridCell candidate, GridCell playerCell) {
        if (candidate == null || !candidate.isRevealed()) {
            return false;
        }
        if (candidate == playerCell) {
            return false;
        }
        if (candidate.getBaseType() != GridType.NORMAL) {
            return false;
        }
        GridType current = candidate.getCurrentType();
        return current == GridType.NORMAL;
    }

    private void emitTealCrossParticles(float originX, float originY) {
        int spawned = 0;
        for (int i = 0; i < PARTICLE_POOL_SIZE && spawned < 10; i++) {
            TealCrossParticle p = particlePool[i];
            if (!p.active) {
                p.active = true;
                p.x = originX + MathUtils.random(-18f, 18f);
                p.y = originY + MathUtils.random(-8f, 8f);
                p.vx = MathUtils.random(-14f, 14f);
                p.vy = MathUtils.random(42f, 86f);
                p.maxLife = MathUtils.random(0.55f, 0.90f);
                p.life = p.maxLife;
                p.size = MathUtils.random(4.5f, 7.5f);
                spawned++;
            }
        }
    }

    private void updateParticles(float delta) {
        for (int i = 0; i < PARTICLE_POOL_SIZE; i++) {
            TealCrossParticle p = particlePool[i];
            if (!p.active) continue;
            p.x += p.vx * delta;
            p.y += p.vy * delta;
            p.life -= delta;
            if (p.life <= 0f) {
                p.active = false;
            }
        }
    }

    public void renderParticles(ShapeRenderer sr) {
        for (int i = 0; i < PARTICLE_POOL_SIZE; i++) {
            TealCrossParticle p = particlePool[i];
            if (!p.active) continue;
            float alpha = MathUtils.clamp(p.life / p.maxLife, 0f, 1f);
            float arm = p.size;
            float thick = Math.max(2f, arm * 0.42f);

            // Bright teal pixel cross (+)
            sr.setColor(0.18f, 1.0f, 0.92f, alpha);
            sr.rect(p.x - thick * 0.5f, p.y - arm, thick, arm * 2f);
            sr.rect(p.x - arm, p.y - thick * 0.5f, arm * 2f, thick);

            // White pixel highlight core
            sr.setColor(0.88f, 1.0f, 0.98f, alpha * 0.9f);
            sr.rect(p.x - thick * 0.35f, p.y - thick * 0.35f, thick * 0.7f, thick * 0.7f);
        }
    }

    public boolean hasActiveTile() {
        return activeLifeCell != null;
    }

    public GridCell getActiveLifeCell() {
        return activeLifeCell;
    }
}
