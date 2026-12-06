package com.ColorCaliber.frontend.state.round;

import com.ColorCaliber.frontend.manager.GameManager;

/**
 * Concrete state for Round 4 (Level 4: Ripple Drops & Omnidroid Mini-Bosses).
 */
public class RoundFourState extends AbstractRoundState {

    @Override
    public void onRoundCleared(RoundManager context) {
        transitionToNextRound(context, new RoundFiveState());
    }

    @Override
    public int getRoundNumber() {
        return 4;
    }

    @Override
    public float getBpm() {
        return GameManager.LEVEL_1_BPM + 3f * GameManager.BPM_INCREMENT_PER_LEVEL;
    }

    @Override
    public String getMusicPath() {
        return "music/BGM_Level_4.ogg";
    }

    @Override
    public boolean shouldActivateWallShips() {
        return false;
    }

    @Override
    public String getAdvanceNotification() {
        return "LEVEL 4! RIPPLE DROPS!";
    }

    @Override
    public float getAdvanceNotificationDuration() {
        return 3.2f;
    }

    @Override
    public String getJumpNotification() {
        return "LEVEL 4! RIPPLE DROPS!";
    }

    @Override
    public float getJumpNotificationDuration() {
        return 3.0f;
    }
}
