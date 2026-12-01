package com.ColorCaliber.frontend.state.wave;

import com.ColorCaliber.frontend.entity.Enemy.EnemyType;
import com.ColorCaliber.frontend.manager.GameManager;

/**
 * Second enemy wave of a round: spawns 5 enemies and transitions to WaveClearedState once defeated.
 */
public class WaveTwoState implements WaveState {

    private static final float SPAWN_Y = 540f;
    private static final float[] SPAWN_XS = new float[] {
        GameManager.ARENA_WIDTH * 0.30f - 16f,
        GameManager.ARENA_WIDTH * 0.40f - 16f,
        GameManager.ARENA_WIDTH * 0.50f - 16f,
        GameManager.ARENA_WIDTH * 0.60f - 16f,
        GameManager.ARENA_WIDTH * 0.70f - 16f
    };

    @Override
    public void enter(WaveManager context) {
        context.spawnFormation(EnemyType.SHOOTER, SPAWN_XS, SPAWN_Y);
        context.getGameManager().showNotification("WAVE 2 INCOMING!", 2.0f);
    }

    @Override
    public void update(WaveManager context, float delta) {
        if (context.getGameManager().getEnemyPool().getActiveCount() == 0) {
            context.setState(new WaveThreeState());
        }
    }

    @Override
    public void exit(WaveManager context) {
    }

    @Override
    public int getWaveNumber() {
        return 2;
    }

    @Override
    public int getRemainingToSpawn() {
        return 0;
    }

    @Override
    public String getWaveLabel() {
        return "WAVE 2 / 3";
    }
}
