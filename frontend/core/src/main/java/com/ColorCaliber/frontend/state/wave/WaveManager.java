package com.ColorCaliber.frontend.state.wave;

import com.ColorCaliber.frontend.entity.Enemy;
import com.ColorCaliber.frontend.entity.Enemy.EnemyType;
import com.ColorCaliber.frontend.manager.GameManager;
import com.ColorCaliber.frontend.state.pacing.EnemySpawnSpec;

import java.util.List;

/**
 * Context class for the Wave State pattern.
 * Manages transitions between enemy waves within the current round.
 */
public class WaveManager {

    public static final float NEXT_WAVE_OVERDRIVE_SECONDS = 20.0f;

    private final GameManager gameManager;
    private WaveState currentState;
    private int roundNumber;

    public WaveManager(GameManager gameManager) {
        this.gameManager = gameManager;
        this.roundNumber = 1;
    }

    public void startForRound(int roundNumber) {
        this.roundNumber = roundNumber;
        if (roundNumber >= 5) {
            setState(new BossWaveState());
        } else {
            setState(new WaveOneState());
        }
    }

    /**
     * Stages the initial wave state for a round without immediately spawning enemies,
     * allowing {@link com.ColorCaliber.frontend.state.pacing.LevelPacingController}
     * to orchestrate the intro delay, grid reveal, and synthwave drop-in sequence.
     */
    public void prepareForRoundIntro(int roundNumber) {
        this.roundNumber = roundNumber;
        if (currentState != null) {
            currentState.exit(this);
        }
        this.currentState = (roundNumber >= 5) ? new BossWaveState() : new WaveOneState();
        gameManager.notifyWaveChanged();
    }

    /**
     * Returns the enemy spawn descriptors for the staged initial wave of the given round.
     */
    public List<EnemySpawnSpec> prepareInitialWaveSpecs(int roundNumber) {
        this.roundNumber = roundNumber;
        if (roundNumber >= 5) {
            if (!(currentState instanceof BossWaveState)) {
                currentState = new BossWaveState();
            }
            return BossWaveState.createSpawnSpecs();
        }
        if (!(currentState instanceof WaveOneState)) {
            currentState = new WaveOneState();
        }
        return WaveOneState.createSpawnSpecsForRound(roundNumber);
    }

    public void setState(WaveState newState) {
        if (currentState != null) {
            currentState.exit(this);
        }
        this.currentState = newState;
        if (currentState != null) {
            currentState.enter(this);
        }
        gameManager.notifyWaveChanged();
    }

    public void update(float delta) {
        if (currentState != null) {
            currentState.update(this, delta);
        }
    }

    public void spawnFormation(EnemyType type, float[] spawnXs, float spawnY) {
        List<EnemySpawnSpec> specs = new java.util.ArrayList<EnemySpawnSpec>(spawnXs.length);
        for (float spawnX : spawnXs) {
            specs.add(new EnemySpawnSpec(type, spawnX, spawnY));
        }
        gameManager.getLevelPacingController().spawnWaveWithDropAndTaunt(specs);
    }

    public GameManager getGameManager() {
        return gameManager;
    }

    public WaveState getCurrentState() {
        return currentState;
    }

    public int getRoundNumber() {
        return roundNumber;
    }

    public int getWaveNumber() {
        return currentState != null ? currentState.getWaveNumber() : 0;
    }

    public String getWaveLabel() {
        return currentState != null ? currentState.getWaveLabel() : "";
    }

    public int getRemainingToSpawn() {
        return currentState != null ? currentState.getRemainingToSpawn() : 0;
    }

    public int getTotalEnemiesLeft() {
        return getRemainingToSpawn() + gameManager.getEnemyPool().getActiveCount();
    }
}
