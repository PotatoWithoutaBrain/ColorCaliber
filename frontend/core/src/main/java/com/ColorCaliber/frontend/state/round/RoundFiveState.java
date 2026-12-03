package com.ColorCaliber.frontend.state.round;

import com.ColorCaliber.frontend.manager.GameManager;
import com.badlogic.gdx.Gdx;

/**
 * Concrete state for Round 5 (Final Boss: Tung Tung Sahur & Space Invader Grid).
 */
public class RoundFiveState extends AbstractRoundState {

    @Override
    public void onRoundCleared(RoundManager context) {
        context.getGameManager().onVictory();
    }

    @Override
    public int getRoundNumber() {
        return 5;
    }

    @Override
    public float getBpm() {
        return GameManager.LEVEL_1_BPM + 4f * GameManager.BPM_INCREMENT_PER_LEVEL;
    }

    @Override
    public String getMusicPath() {
        if (Gdx.files != null && Gdx.files.internal("music/BGM_Level_5.mp3").exists()) {
            return "music/BGM_Level_5.mp3";
        }
        return "music/BGM_Level_4.mp3";
    }

    @Override
    public boolean shouldActivateWallShips() {
        return true;
    }

    @Override
    public String getAdvanceNotification() {
        return "LEVEL 5! BOSS: TUNG TUNG SAHUR & SPACE INVADERS!";
    }

    @Override
    public float getAdvanceNotificationDuration() {
        return 3.5f;
    }

    @Override
    public String getJumpNotification() {
        return "LEVEL 5! BOSS BATTLE!";
    }

    @Override
    public float getJumpNotificationDuration() {
        return 3.0f;
    }
}
