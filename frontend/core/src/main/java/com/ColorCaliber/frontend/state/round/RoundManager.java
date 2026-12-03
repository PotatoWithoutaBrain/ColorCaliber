package com.ColorCaliber.frontend.state.round;

import com.ColorCaliber.frontend.manager.GameManager;
import com.ColorCaliber.frontend.state.wave.WaveManager;
import com.badlogic.gdx.math.MathUtils;

/**
 * Context class for the Round State pattern.
 * Coordinates round transitions and delegates enemy wave updates to {@link WaveManager}.
 */
public class RoundManager {

    private final GameManager gameManager;
    private final WaveManager waveManager;
    private RoundState currentState;

    public RoundManager(GameManager gameManager) {
        this.gameManager = gameManager;
        this.waveManager = new WaveManager(gameManager);
    }

    public void startFirstRound() {
        setState(new RoundOneState(), false);
    }

    public void setState(RoundState newState, boolean triggerWallBanner) {
        if (currentState != null) {
            currentState.exit(this);
        }
        this.currentState = newState;
        if (currentState != null) {
            currentState.enter(this, triggerWallBanner);
        }
    }

    public void update(float delta) {
        if (currentState != null) {
            currentState.update(this, delta);
        }
    }

    public void advanceToNextRound() {
        if (currentState != null) {
            currentState.onRoundCleared(this);
        }
    }

    public void jumpToRound(int targetRound) {
        int clamped = MathUtils.clamp(targetRound, 1, GameManager.MAX_ROUNDS);
        RoundState targetState = createRoundState(clamped);
        boolean showBanner = (clamped >= 2);
        setState(targetState, showBanner);
        gameManager.showNotification(targetState.getJumpNotification(), targetState.getJumpNotificationDuration());
    }

    private RoundState createRoundState(int roundNumber) {
        switch (roundNumber) {
            case 2:
                return new RoundTwoState();
            case 3:
                return new RoundThreeState();
            case 4:
                return new RoundFourState();
            case 5:
                return new RoundFiveState();
            case 1:
            default:
                return new RoundOneState();
        }
    }

    public GameManager getGameManager() {
        return gameManager;
    }

    public WaveManager getWaveManager() {
        return waveManager;
    }

    public RoundState getCurrentState() {
        return currentState;
    }

    public int getCurrentRoundNumber() {
        return currentState != null ? currentState.getRoundNumber() : 1;
    }
}
