package com.ColorCaliber.frontend.state.boss;

import com.ColorCaliber.frontend.entity.Enemy;
import com.ColorCaliber.frontend.entity.Player;
import com.ColorCaliber.frontend.manager.GameManager;
import com.ColorCaliber.frontend.pool.BulletPool;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/**
 * State pattern interface for the two-phase Boss combat state machine.
 */
public interface BossPhaseState {
    void enter(Enemy boss);
    void update(Enemy boss, float delta, Player player, BulletPool bulletPool,
                float arenaWidth, float arenaHeight, GameManager gameManager);
    default void renderBeam(Enemy boss, ShapeRenderer shapeRenderer) {
    }
    int getPhaseNumber();
}
