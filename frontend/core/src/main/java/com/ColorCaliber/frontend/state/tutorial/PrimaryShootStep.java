package com.ColorCaliber.frontend.state.tutorial;

import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.manager.GameManager;

/**
 * Tutorial Step 3: Teaches mouse-cursor aiming and primary Gun 0.2s anti-spam cadence.
 */
public class PrimaryShootStep extends BriefedTutorialStepState {

    @Override
    public void enter(TutorialState context) {
        GameManager gm = context.getGameManager();
        gm.getPlayer().chooseSimpleWeapon();

        TutorialDummy dummy = TutorialPropFactory.createDummy(gm.getGridArena(), 11, 11, 100f);
        context.setTargetDummy(dummy);

        startBriefing(
            context,
            "SYSTEM // PRIMARY GUN",
            "AIM WITH YOUR [MOUSE CURSOR] AND PRESS [LEFT CLICK] TO FIRE TIAN'S PRIMARY GUN. SHOTS HAVE A STRICT 0.2s COOLDOWN — TIME YOUR CLICKS!",
            "STEP 3 / 6",
            "OBJECTIVE: DESTROY TRAINING TARGET [HP: 100]"
        );
    }

    @Override
    public void update(TutorialState context, float delta) {
        if (isBriefing()) {
            return;
        }
        TutorialDummy dummy = context.getTargetDummy();
        if (dummy == null || !dummy.isActive()) {
            context.setStepState(new DashStep());
        }
    }

    @Override
    public void onDummyHit(TutorialState context, float damage, boolean destroyed) {
        TutorialDummy dummy = context.getTargetDummy();
        if (destroyed) {
            AudioManager.getInstance().playEnemyDeathSound();
            context.setStepState(new DashStep());
        } else if (dummy != null) {
            AudioManager.getInstance().playEnemyHitSound();
            int hpLeft = (int) Math.ceil(dummy.getHp());
            updateObjectiveHint(context, "OBJECTIVE: DESTROY TRAINING TARGET [HP: " + hpLeft + "]");
        }
    }

    @Override
    public void exit(TutorialState context) {
        context.setTargetDummy(null);
    }

    @Override
    protected boolean allowDashDuringTask() {
        return false;
    }
}
