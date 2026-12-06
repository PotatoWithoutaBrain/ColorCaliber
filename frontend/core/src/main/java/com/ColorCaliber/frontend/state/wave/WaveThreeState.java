package com.ColorCaliber.frontend.state.wave;

import com.ColorCaliber.frontend.entity.Enemy.EnemyType;
import com.ColorCaliber.frontend.manager.GameManager;
import com.ColorCaliber.frontend.state.pacing.EnemySpawnSpec;

import java.util.ArrayList;
import java.util.List;

/**
 * Third enemy wave of Rounds 1..3 with custom compositions:
 * - Round 1: 5x Type 1
 * - Round 2: 3x Type 1 + 4 mixed (2x Type 2 + 2x Type 3)
 * - Round 3: 6 mixed (3x Type 2 + 3x Type 3)
 */
public class WaveThreeState implements WaveState {

    private static final float SPAWN_Y = 540f;
    private static final float[] FIVE_XS = new float[] {
        GameManager.ARENA_WIDTH * 0.30f - 16f,
        GameManager.ARENA_WIDTH * 0.40f - 16f,
        GameManager.ARENA_WIDTH * 0.50f - 16f,
        GameManager.ARENA_WIDTH * 0.60f - 16f,
        GameManager.ARENA_WIDTH * 0.70f - 16f
    };
    private static final float[] THREE_XS = new float[] {
        GameManager.ARENA_WIDTH * 0.34f - 16f,
        GameManager.ARENA_WIDTH * 0.50f - 16f,
        GameManager.ARENA_WIDTH * 0.66f - 16f
    };
    private static final float[] FOUR_XS = new float[] {
        GameManager.ARENA_WIDTH * 0.32f - 20f,
        GameManager.ARENA_WIDTH * 0.44f - 20f,
        GameManager.ARENA_WIDTH * 0.56f - 20f,
        GameManager.ARENA_WIDTH * 0.68f - 20f
    };

    @Override
    public void enter(WaveManager context) {
        int round = context.getRoundNumber();
        List<EnemySpawnSpec> specs = new ArrayList<EnemySpawnSpec>();

        if (round == 2) {
            // Round 2: 1x Type 1 + 4x Type 2
            specs.add(new EnemySpawnSpec(EnemyType.SHOOTER, GameManager.ARENA_WIDTH * 0.50f - 16f, SPAWN_Y));
            for (float x : FOUR_XS) {
                specs.add(new EnemySpawnSpec(EnemyType.ENEMY_TYPE_2, x, SPAWN_Y - 50f));
            }
        } else if (round == 3) {
            // 6 mixed (3x Type 2 + 3x Type 3)
            for (float x : THREE_XS) {
                specs.add(new EnemySpawnSpec(EnemyType.ENEMY_TYPE_2, x, SPAWN_Y));
                specs.add(new EnemySpawnSpec(EnemyType.ENEMY_TYPE_3, x, SPAWN_Y - 55f));
            }
        } else if (round == 4) {
            // Round 4: 2x Omnidroid mini-bosses
            specs.add(new EnemySpawnSpec(EnemyType.OMNIDROID, GameManager.ARENA_WIDTH * 0.34f - 64f, SPAWN_Y - 20f));
            specs.add(new EnemySpawnSpec(EnemyType.OMNIDROID, GameManager.ARENA_WIDTH * 0.66f - 64f, SPAWN_Y - 20f));
        } else {
            // Round 1: 5x Type 1
            for (float x : FIVE_XS) {
                specs.add(new EnemySpawnSpec(EnemyType.SHOOTER, x, SPAWN_Y));
            }
        }

        context.getGameManager().getHudFacade().setNextWaveTimerText(null);
        context.getGameManager().getLevelPacingController().spawnWaveWithDropAndTaunt(specs);
        context.getGameManager().showNotification("WAVE 3 INCOMING!", 2.2f);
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
