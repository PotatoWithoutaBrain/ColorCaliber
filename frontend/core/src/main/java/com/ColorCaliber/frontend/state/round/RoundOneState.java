package com.ColorCaliber.frontend.state.round;

import com.ColorCaliber.frontend.manager.GameManager;

/**
 * Concrete state for Round 1 (Level 1).
 */
public class RoundOneState extends AbstractRoundState {

    @Override
    public void onRoundCleared(RoundManager context) {
        transitionToNextRound(context, new RoundTwoState());
    }

    @Override
    public int getRoundNumber() {
        return 1;
    }

    @Override
    public float getBpm() {
        return GameManager.LEVEL_1_BPM;
    }

    @Override
    public String getMusicPath() {
        return "music/BGM_Level_1.mp3";
    }

    @Override
    public boolean shouldActivateWallShips() {
        return false;
    }

    @Override
    public String getAdvanceNotification() {
        return "LEVEL 1!";
    }

    @Override
    public float getAdvanceNotificationDuration() {
        return 2.0f;
    }

    @Override
    public String getJumpNotification() {
        return "LEVEL 1";
    }

    @Override
    public float getJumpNotificationDuration() {
        return 1.8f;
    }
}
