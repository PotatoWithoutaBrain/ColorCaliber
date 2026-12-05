package com.ColorCaliber.frontend.state.pacing;

/**
 * State pattern interface driving each stage of a level's beat-synchronized intro
 * and transition into active combat.
 */
public interface LevelIntroState {
    void enter(LevelPacingController context);
    void update(LevelPacingController context, float delta);
    void onBeat(LevelPacingController context, int beatIndex, float bpm);
    void exit(LevelPacingController context);
    boolean isCombatActive();
    String getPhaseLabel();
}
