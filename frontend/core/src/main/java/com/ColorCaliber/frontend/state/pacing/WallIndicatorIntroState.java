package com.ColorCaliber.frontend.state.pacing;

import com.ColorCaliber.frontend.grid.DotMatrixWalls;
import com.ColorCaliber.frontend.manager.GameManager;

/**
 * Phase 1 of the level intro sequence:
 * Holds enemy and floor-pattern spawning while the raised isometric walls play
 * their side-to-side flashing level indicator ("LVL X"), then advances cleanly
 * on the next musical beat once the wall flash cycle completes.
 */
public class WallIndicatorIntroState implements LevelIntroState {

    private static final int MIN_BEATS_BEFORE_ADVANCE = 2;
    private static final int MAX_SAFETY_BEATS = 10;

    private int beatsElapsed;
    private boolean wallIndicatorFinished;

    @Override
    public void enter(LevelPacingController context) {
        this.beatsElapsed = 0;
        this.wallIndicatorFinished = false;

        GameManager gm = context.getGameManager();
        int round = context.getRoundNumber();

        // Trigger the side-to-side flashing wall banner + colorful floor grid flash; defer wall ships until CombatActiveState
        gm.getGridArena().getDotMatrixWalls().triggerLevelUp(round, false);
        gm.getGridArena().triggerColorfulWaveFlash(round == 1 ? 1.55f : 0.95f);
        gm.updateWaveCountdownText("LEVEL " + round + " — STANDBY");
    }

    @Override
    public void update(LevelPacingController context, float delta) {
        DotMatrixWalls walls = context.getGameManager().getGridArena().getDotMatrixWalls();
        if (walls.getAnimationMode() != DotMatrixWalls.AnimationMode.LEVEL_UP) {
            wallIndicatorFinished = true;
        }
    }

    @Override
    public void onBeat(LevelPacingController context, int beatIndex, float bpm) {
        beatsElapsed++;
        DotMatrixWalls walls = context.getGameManager().getGridArena().getDotMatrixWalls();
        if (walls.getAnimationMode() != DotMatrixWalls.AnimationMode.LEVEL_UP) {
            wallIndicatorFinished = true;
        } else if (beatsElapsed <= 3) {
            context.getGameManager().getGridArena().triggerColorfulWaveFlash(0.45f);
        }

        boolean ready = wallIndicatorFinished && beatsElapsed >= MIN_BEATS_BEFORE_ADVANCE;
        if (ready || beatsElapsed >= MAX_SAFETY_BEATS) {
            context.setState(new GridRevealIntroState());
        }
    }

    @Override
    public void exit(LevelPacingController context) {
    }

    @Override
    public boolean isCombatActive() {
        return false;
    }

    @Override
    public String getPhaseLabel() {
        return "WALL_INDICATOR";
    }
}
