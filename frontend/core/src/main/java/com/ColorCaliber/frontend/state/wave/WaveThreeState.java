package com.ColorCaliber.frontend.state.wave;

import com.ColorCaliber.frontend.entity.Enemy.EnemyType;
import com.ColorCaliber.frontend.manager.GameManager;

/**
 * Third enemy wave of a round:
 * - Rounds 1..3: spawns 2 of Enemy Type 2 (Xtal burst shooter) and 2 of Enemy Type 3 (2x laser sniper).
 * - Round 4: spawns ONLY 2 of Enemy Type 4 (Omnidroid 4x mini-boss with 2 lives).
 */
public class WaveThreeState implements WaveState {

    private static final float SPAWN_Y = 540f;
    private static final float[] TYPE_2_SPAWN_XS = new float[] {
        GameManager.ARENA_WIDTH * 0.34f - 16f,
        GameManager.ARENA_WIDTH * 0.66f - 16f
    };
    private static final float[] TYPE_3_SPAWN_XS = new float[] {
        GameManager.ARENA_WIDTH * 0.44f - 32f,
        GameManager.ARENA_WIDTH * 0.56f - 32f
    };
    private static final float[] OMNIDROID_SPAWN_XS = new float[] {
        GameManager.ARENA_WIDTH * 0.34f - 64f,
        GameManager.ARENA_WIDTH * 0.66f - 64f
    };

    @Override
    public void enter(WaveManager context) {
        if (context.getRoundNumber() == 4) {
            context.spawnFormation(EnemyType.OMNIDROID, OMNIDROID_SPAWN_XS, SPAWN_Y - 20f);
            context.getGameManager().showNotification("FINAL WAVE! 2x OMNIDROID MINI-BOSS!", 2.8f);
        } else {
            context.spawnFormation(EnemyType.ENEMY_TYPE_2, TYPE_2_SPAWN_XS, SPAWN_Y);
            context.spawnFormation(EnemyType.ENEMY_TYPE_3, TYPE_3_SPAWN_XS, SPAWN_Y);
            context.getGameManager().showNotification("WAVE 3 INCOMING!", 2.2f);
        }
    }

    @Override
    public void update(WaveManager context, float delta) {
        if (context.getGameManager().getEnemyPool().getActiveCount() == 0) {
            context.setState(new WaveClearedState());
        }
    }

    @Override
    public void exit(WaveManager context) {
    }

    @Override
    public int getWaveNumber() {
        return 3;
    }

    @Override
    public int getRemainingToSpawn() {
        return 0;
    }

    @Override
    public String getWaveLabel() {
        return "WAVE 3 / 3";
    }
}
