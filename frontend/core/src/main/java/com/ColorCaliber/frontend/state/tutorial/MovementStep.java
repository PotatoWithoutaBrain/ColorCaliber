package com.ColorCaliber.frontend.state.tutorial;

import com.ColorCaliber.frontend.grid.ColourGridArena;
import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.manager.GameManager;

import java.util.List;

/**
 * Tutorial Step 2: Teaches isometric movement (WASD / Arrow keys) via 3 glowing waypoints.
 */
public class MovementStep extends BriefedTutorialStepState {

    private int reachedCount = 0;

    @Override
    public void enter(TutorialState context) {
        GameManager gm = context.getGameManager();
        ColourGridArena arena = gm.getGridArena();

        List<TutorialWaypoint> waypoints = context.getWaypoints();
        waypoints.clear();
        waypoints.add(TutorialPropFactory.createWaypoint(arena, 6, 6));
        waypoints.add(TutorialPropFactory.createWaypoint(arena, 12, 6));
        waypoints.add(TutorialPropFactory.createWaypoint(arena, 9, 11));

        reachedCount = 0;
        startBriefing(
            context,
            "SYSTEM // MOVEMENT",
            "USE [W A S D] OR [ARROW KEYS] TO MOVE TIAN ACROSS THE ISOMETRIC GRID. GREEN PADS HEAL YOU — AVOID RED HAZARD TILES!",
            "STEP 2 / 6",
            "OBJECTIVE: MOVE TO ALL WAYPOINTS [0 / 3]"
        );
    }

    @Override
    public void update(TutorialState context, float delta) {
        if (isBriefing()) {
            return;
        }
        GameManager gm = context.getGameManager();
        List<TutorialWaypoint> waypoints = context.getWaypoints();
        int nowReached = 0;
        for (int i = 0; i < waypoints.size(); i++) {
            TutorialWaypoint wp = waypoints.get(i);
            boolean wasReached = wp.isReached();
            wp.update(delta, gm.getPlayer());
            if (!wasReached && wp.isReached()) {
                AudioManager.getInstance().playUpgradeSound();
            }
            if (wp.isReached()) {
                nowReached++;
            }
        }

        if (nowReached != reachedCount) {
            reachedCount = nowReached;
            updateObjectiveHint(context, "OBJECTIVE: MOVE TO ALL WAYPOINTS [" + reachedCount + " / 3]");
        }

        if (reachedCount >= waypoints.size()) {
            context.setStepState(new PrimaryShootStep());
        }
    }

    @Override
    public void exit(TutorialState context) {
        context.getWaypoints().clear();
    }

    @Override
    protected boolean allowShootingDuringTask() {
        return false;
    }

    @Override
    protected boolean allowDashDuringTask() {
        return false;
    }
}
