package com.ColorCaliber.frontend.state.round;

import com.ColorCaliber.frontend.manager.GameManager;

/**
 * Concrete state for Round 2 (Level 2).
 */
public class RoundTwoState extends AbstractRoundState {

    @Override
    public void onRoundCleared(RoundManager context) {
        transitionToNextRound(context, new RoundThreeState());
    }

    @Override
    public int getRoundNumber() {
        return 2;
    }

    @Override
    public float getBpm() {
        return GameManager.LEVEL_1_BPM + GameManager.BPM_INCREMENT_PER_LEVEL;
    }

    @Override
    public String getMusicPath() {
        return "music/BGM_Level_2.mp3";
    }

    @Override
    public boolean shouldActivateWallShips() {
        return false;
    }

    @Override
    public String getAdvanceNotification() {
        return "LEVEL 2!";
    }

    @Override
    public float getAdvanceNotificationDuration() {
        return 2.5f;
    }

    @Override
    public String getJumpNotification() {
        return "LEVEL 2!";
    }

    @Override
    public float getJumpNotificationDuration() {
        return 2.2f;
    }
}
