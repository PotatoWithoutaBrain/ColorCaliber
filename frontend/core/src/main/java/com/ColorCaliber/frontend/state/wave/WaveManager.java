package com.ColorCaliber.frontend.state.wave;

import com.ColorCaliber.frontend.entity.Enemy;
import com.ColorCaliber.frontend.entity.Enemy.EnemyType;
import com.ColorCaliber.frontend.manager.GameManager;

/**
 * Context class for the Wave State pattern.
 * Manages transitions between enemy waves within the current round.
 */
public class WaveManager {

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
        for (float spawnX : spawnXs) {
            Enemy enemy = gameManager.getEnemyPool().spawnEnemy(
                type,
                spawnX,
                spawnY,
                roundNumber,
                GameManager.ARENA_WIDTH,
                GameManager.ARENA_HEIGHT
            );
            if (enemy != null) {
                gameManager.getGridArena().clampToIsometricStage(enemy);
            }
        }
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
