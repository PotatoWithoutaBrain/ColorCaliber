package com.ColorCaliber.frontend.state.pacing;

/**
 * Command pattern interface representing a discrete beat-triggered staging cue
 * during the level intro sequence.
 */
public interface IntroCueCommand {
    void execute(LevelPacingController context);
}
