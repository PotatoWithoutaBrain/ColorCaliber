package com.ColorCaliber.frontend.state.tutorial;

import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.manager.GameManager;

/**
 * Tutorial Step 4: Teaches Dash Roll ([SPACE]), invulnerability frames (i-frames),
 * and the 5-segment Dodge Cooldown Bar under Tian's hearts.
 */
public class DashStep extends BriefedTutorialStepState {

    private static final int REQUIRED_DASHES = 2;
    private int dashCount = 0;

    @Override
    public void enter(TutorialState context) {
        dashCount = 0;
        startBriefing(
            context,
            "SYSTEM // DODGE ROLL",
            "PRESS [SPACE] TO DASH ROLL! DASHING GRANTS TIAN BRIEF INVULNERABILITY (I-FRAMES) THROUGH BULLETS & RED TILES. WATCH THE 5-SEGMENT DODGE BAR RECHARGE!",
            "STEP 4 / 6",
            "OBJECTIVE: PERFORM DASH ROLLS [0 / " + REQUIRED_DASHES + "]"
        );
    }

    @Override
    public void update(TutorialState context, float delta) {
    }

    @Override
    public void onPlayerDashed(TutorialState context) {
        if (isBriefing()) {
            return;
        }
        dashCount++;
        AudioManager.getInstance().playDodgeRollSound();
        updateObjectiveHint(
            context,
            "OBJECTIVE: PERFORM DASH ROLLS [" + Math.min(dashCount, REQUIRED_DASHES) + " / " + REQUIRED_DASHES + "]"
        );
        if (dashCount >= REQUIRED_DASHES) {
            context.setStepState(new HealthTileTutorialStep());
        }
    }

    @Override
    public void exit(TutorialState context) {
    }
}
