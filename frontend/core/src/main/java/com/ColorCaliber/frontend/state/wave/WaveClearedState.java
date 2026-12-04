package com.ColorCaliber.frontend.state.wave;

import com.ColorCaliber.frontend.manager.GameManager;

/**
 * Terminal wave state for a round after all enemy waves have been cleared.
 * Gives the player 5 seconds to collect diamonds before advancing to the next round.
 */
public class WaveClearedState implements WaveState {

    public static final float ROUND_END_DELAY = 5.0f;

    private float countdownTimer;
    private boolean roundAdvanced;

    @Override
    public void enter(WaveManager context) {
        this.countdownTimer = ROUND_END_DELAY;
        this.roundAdvanced = false;
        context.getGameManager().showNotification("WAVES CLEARED! 5s TO COLLECT DIAMONDS!", 2.5f);
    }

    @Override
    public void update(WaveManager context, float delta) {
        if (roundAdvanced) {
            return;
        }
        countdownTimer -= delta;
        context.getGameManager().updateWaveCountdownText(getWaveLabel());
        if (countdownTimer <= 0f) {
            countdownTimer = 0f;
            roundAdvanced = true;
            context.getGameManager().advanceToNextRound();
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
        return String.format("NEXT ROUND: %.1fs", Math.max(0f, countdownTimer));
    }

    public float getCountdownTimer() {
        return Math.max(0f, countdownTimer);
    }
}
