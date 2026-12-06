package com.ColorCaliber.frontend.state.round;

import com.ColorCaliber.frontend.manager.GameManager;

/**
 * Concrete state for Round 3 (Level 3: Circle into Rings).
 */
public class RoundThreeState extends AbstractRoundState {

    @Override
    public void onRoundCleared(RoundManager context) {
        transitionToNextRound(context, new RoundFourState());
    }

    @Override
    public int getRoundNumber() {
        return 3;
    }

    @Override
    public float getBpm() {
        return GameManager.LEVEL_1_BPM + 2f * GameManager.BPM_INCREMENT_PER_LEVEL;
    }

    @Override
    public String getMusicPath() {
        return "music/BGM_Level_3.ogg";
    }

    @Override
    public boolean shouldActivateWallShips() {
        return false;
    }

    @Override
    public String getAdvanceNotification() {
        return "LEVEL 3! CIRCLE INTO RINGS!";
    }

    @Override
    public float getAdvanceNotificationDuration() {
        return 2.8f;
    }

    @Override
    public String getJumpNotification() {
        return "LEVEL 3! CIRCLE INTO RINGS!";
    }

    @Override
    public float getJumpNotificationDuration() {
        return 2.5f;
    }
}
