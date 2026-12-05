package com.ColorCaliber.frontend.state.pacing;

/**
 * Concrete {@link IntroCueCommand} that triggers a synthwave neon rim flash
 * across the isometric stage.
 */
public class TriggerSynthwaveFlashCommand implements IntroCueCommand {

    private final float duration;

    public TriggerSynthwaveFlashCommand(float duration) {
        this.duration = duration;
    }

    @Override
    public void execute(LevelPacingController context) {
        context.getGameManager().getGridArena().triggerStageSynthwaveFlash(duration);
    }
}
