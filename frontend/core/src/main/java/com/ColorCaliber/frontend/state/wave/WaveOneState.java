package com.ColorCaliber.frontend.state.wave;

import com.ColorCaliber.frontend.entity.Enemy.EnemyType;
import com.ColorCaliber.frontend.manager.GameManager;
import com.ColorCaliber.frontend.state.pacing.EnemySpawnSpec;

import java.util.ArrayList;
import java.util.List;

/**
 * First enemy wave of a round: spawns 3 enemies and transitions to Wave 2 once cleared.
 */
public class WaveOneState implements WaveState {

    private static final float SPAWN_Y = 540f;
    private static final float[] SPAWN_XS = new float[] {
        GameManager.ARENA_WIDTH * 0.38f - 16f,
        GameManager.ARENA_WIDTH * 0.50f - 16f,
        GameManager.ARENA_WIDTH * 0.62f - 16f
    };

    public static List<EnemySpawnSpec> createSpawnSpecs() {
        List<EnemySpawnSpec> specs = new ArrayList<EnemySpawnSpec>(SPAWN_XS.length);
        for (float spawnX : SPAWN_XS) {
            specs.add(new EnemySpawnSpec(EnemyType.SHOOTER, spawnX, SPAWN_Y));
        }
        return specs;
    }

    @Override
    public void enter(WaveManager context) {
        context.spawnFormation(EnemyType.SHOOTER, SPAWN_XS, SPAWN_Y);
    }

    @Override
    public void update(WaveManager context, float delta) {
        if (context.getGameManager().getEnemyPool().getActiveCount() == 0) {
            context.setState(new WaveTwoState());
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
        return "WAVE 1 / 3";
    }
}
