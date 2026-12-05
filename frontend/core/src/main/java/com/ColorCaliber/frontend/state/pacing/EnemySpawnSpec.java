package com.ColorCaliber.frontend.state.pacing;

import com.ColorCaliber.frontend.entity.Enemy.EnemyType;

/**
 * Immutable spawn descriptor for staging an enemy drop-in during level intros.
 */
public final class EnemySpawnSpec {
    private final EnemyType type;
    private final float targetX;
    private final float targetY;

    public EnemySpawnSpec(EnemyType type, float targetX, float targetY) {
        this.type = type;
        this.targetX = targetX;
        this.targetY = targetY;
    }

    public EnemyType getType() {
        return type;
    }

    public float getTargetX() {
        return targetX;
    }

    public float getTargetY() {
        return targetY;
    }
}
