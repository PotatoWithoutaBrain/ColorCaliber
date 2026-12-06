package com.ColorCaliber.frontend.state.wave;

import com.ColorCaliber.frontend.entity.Enemy.EnemyType;
import com.ColorCaliber.frontend.manager.GameManager;
import com.ColorCaliber.frontend.state.pacing.EnemySpawnSpec;

import java.util.ArrayList;
import java.util.List;

/**
 * First enemy wave of each round with custom per-round compositions and
 * a 20.0-second Next-Wave Overdrive timer:
 * - Round 1: 5x Type 1
 * - Round 2: 5x Type 1
 * - Round 3: 3x Type 3
 * - Round 4: 3x Type 1 + 2x Type 3
 */
public class WaveOneState implements WaveState {

    private static final float SPAWN_Y = 540f;
    private static final float[] FIVE_XS = new float[] {
        GameManager.ARENA_WIDTH * 0.30f - 16f,
        GameManager.ARENA_WIDTH * 0.40f - 16f,
        GameManager.ARENA_WIDTH * 0.50f - 16f,
        GameManager.ARENA_WIDTH * 0.60f - 16f,
        GameManager.ARENA_WIDTH * 0.70f - 16f
    };
    private static final float[] THREE_XS = new float[] {
        GameManager.ARENA_WIDTH * 0.36f - 24f,
        GameManager.ARENA_WIDTH * 0.50f - 24f,
        GameManager.ARENA_WIDTH * 0.64f - 24f
    };
    private static final float[] TWO_XS = new float[] {
        GameManager.ARENA_WIDTH * 0.40f - 24f,
        GameManager.ARENA_WIDTH * 0.60f - 24f
    };

    private float overdriveTimer = WaveManager.NEXT_WAVE_OVERDRIVE_SECONDS;

    public static List<EnemySpawnSpec> createSpawnSpecs() {
        return createSpawnSpecsForRound(1);
    }

    public static List<EnemySpawnSpec> createSpawnSpecsForRound(int roundNumber) {
        List<EnemySpawnSpec> specs = new ArrayList<EnemySpawnSpec>();
        if (roundNumber == 3) {
            for (float x : THREE_XS) {
                specs.add(new EnemySpawnSpec(EnemyType.ENEMY_TYPE_3, x, SPAWN_Y));
            }
        } else if (roundNumber == 4) {
            for (float x : THREE_XS) {
                specs.add(new EnemySpawnSpec(EnemyType.SHOOTER, x, SPAWN_Y));
            }
            for (float x : TWO_XS) {
                specs.add(new EnemySpawnSpec(EnemyType.ENEMY_TYPE_3, x, SPAWN_Y - 55f));
            }
        } else {
            // Rounds 1 & 2: 5x Type 1
            for (float x : FIVE_XS) {
                specs.add(new EnemySpawnSpec(EnemyType.SHOOTER, x, SPAWN_Y));
            }
        }
        return specs;
    }

    @Override
    public void enter(WaveManager context) {
        this.overdriveTimer = WaveManager.NEXT_WAVE_OVERDRIVE_SECONDS;
        context.getGameManager().getLevelPacingController().spawnWaveWithDropAndTaunt(
            createSpawnSpecsForRound(context.getRoundNumber())
        );
    }

    @Override
    public void update(WaveManager context, float delta) {
        overdriveTimer = Math.max(0f, overdriveTimer - delta);
        int secs = (int) Math.ceil(overdriveTimer);
        context.getGameManager().getHudFacade().setNextWaveTimerText(String.format("NEXT WAVE IN: %02d", secs));

        boolean allCleared = context.getGameManager().getEnemyPool().getActiveCount() == 0;
        if (allCleared || overdriveTimer <= 0f) {
            context.setState(new WaveTwoState());
        }
    }

    @Override
    public void exit(WaveManager context) {
        context.getGameManager().getHudFacade().setNextWaveTimerText(null);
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
        return "WAVE 1";
    }
}
