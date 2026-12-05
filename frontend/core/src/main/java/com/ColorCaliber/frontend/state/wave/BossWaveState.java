package com.ColorCaliber.frontend.state.wave;

import com.ColorCaliber.frontend.entity.Enemy.EnemyType;
import com.ColorCaliber.frontend.manager.GameManager;
import com.ColorCaliber.frontend.state.pacing.EnemySpawnSpec;

import java.util.ArrayList;
import java.util.List;

/**
 * Boss wave for Level 5: spawns the placeholder Boss (Tung Tung Sahur).
 */
public class BossWaveState implements WaveState {

    private static final float SPAWN_Y = 530f;
    private static final float[] BOSS_SPAWN_XS = new float[] {
        GameManager.ARENA_WIDTH * 0.50f - 48f
    };

    public static List<EnemySpawnSpec> createSpawnSpecs() {
        List<EnemySpawnSpec> specs = new ArrayList<EnemySpawnSpec>(BOSS_SPAWN_XS.length);
        for (float spawnX : BOSS_SPAWN_XS) {
            specs.add(new EnemySpawnSpec(EnemyType.BOSS, spawnX, SPAWN_Y));
        }
        return specs;
    }

    @Override
    public void enter(WaveManager context) {
        context.spawnFormation(EnemyType.BOSS, BOSS_SPAWN_XS, SPAWN_Y);
        context.getGameManager().showNotification("BOSS WAVE: TUNG TUNG SAHUR!", 2.8f);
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
        return 1;
    }

    @Override
    public int getRemainingToSpawn() {
        return 0;
    }

    @Override
    public String getWaveLabel() {
        return "BOSS WAVE";
    }
}
