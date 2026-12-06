package com.ColorCaliber.frontend.state.wave;

import com.ColorCaliber.frontend.entity.Enemy.EnemyType;
import com.ColorCaliber.frontend.manager.GameManager;
import com.ColorCaliber.frontend.state.pacing.EnemySpawnSpec;

import java.util.ArrayList;
import java.util.List;

/**
 * Second enemy wave of each round with custom per-round compositions and
 * a 20.0-second Next-Wave Overdrive timer (for 3-wave rounds):
 * - Round 1: 5x Type 1
 * - Round 2: 2x Type 2 + 2x Type 3
 * - Round 3: 5x Type 2
 * - Round 4: 5x Type 3 (final wave of Round 4 -> transitions to WaveClearedState)
 */
public class WaveTwoState implements WaveState {

    private static final float SPAWN_Y = 540f;
    private static final float[] FIVE_XS = new float[] {
        GameManager.ARENA_WIDTH * 0.30f - 16f,
        GameManager.ARENA_WIDTH * 0.40f - 16f,
        GameManager.ARENA_WIDTH * 0.50f - 16f,
        GameManager.ARENA_WIDTH * 0.60f - 16f,
        GameManager.ARENA_WIDTH * 0.70f - 16f
    };
    private static final float[] TWO_OUTER_XS = new float[] {
        GameManager.ARENA_WIDTH * 0.34f - 16f,
        GameManager.ARENA_WIDTH * 0.66f - 16f
    };
    private static final float[] TWO_INNER_XS = new float[] {
        GameManager.ARENA_WIDTH * 0.44f - 28f,
        GameManager.ARENA_WIDTH * 0.56f - 28f
    };

    private float overdriveTimer = WaveManager.NEXT_WAVE_OVERDRIVE_SECONDS;

    @Override
    public void enter(WaveManager context) {
        this.overdriveTimer = WaveManager.NEXT_WAVE_OVERDRIVE_SECONDS;
        int round = context.getRoundNumber();
        List<EnemySpawnSpec> specs = new ArrayList<EnemySpawnSpec>();

        if (round == 2) {
            // Round 2: 4x Type 2
            float[] fourXs = new float[] {
                GameManager.ARENA_WIDTH * 0.32f - 16f,
                GameManager.ARENA_WIDTH * 0.44f - 16f,
                GameManager.ARENA_WIDTH * 0.56f - 16f,
                GameManager.ARENA_WIDTH * 0.68f - 16f
            };
            for (float x : fourXs) {
                specs.add(new EnemySpawnSpec(EnemyType.ENEMY_TYPE_2, x, SPAWN_Y));
            }
        } else if (round == 3) {
            for (float x : FIVE_XS) {
                specs.add(new EnemySpawnSpec(EnemyType.ENEMY_TYPE_2, x, SPAWN_Y));
            }
        } else if (round == 4) {
            for (float x : FIVE_XS) {
                specs.add(new EnemySpawnSpec(EnemyType.ENEMY_TYPE_3, x, SPAWN_Y));
            }
        } else {
            // Round 1: 5x Type 1
            for (float x : FIVE_XS) {
                specs.add(new EnemySpawnSpec(EnemyType.SHOOTER, x, SPAWN_Y));
            }
        }

        context.getGameManager().getLevelPacingController().spawnWaveWithDropAndTaunt(specs);
        context.getGameManager().showNotification("WAVE 2 INCOMING!", 2.0f);
    }

    @Override
    public void update(WaveManager context, float delta) {
        overdriveTimer = Math.max(0f, overdriveTimer - delta);
        int secs = (int) Math.ceil(overdriveTimer);
        context.getGameManager().getHudFacade().setNextWaveTimerText(String.format("NEXT WAVE IN: %02d", secs));

        boolean allCleared = context.getGameManager().getEnemyPool().getActiveCount() == 0;
        if (allCleared || overdriveTimer <= 0f) {
            context.setState(new WaveThreeState());
        }
    }

    @Override
    public void exit(WaveManager context) {
        context.getGameManager().getHudFacade().setNextWaveTimerText(null);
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
        return "WAVE 2";
    }
}
