package com.ColorCaliber.frontend.state.tutorial;

import com.ColorCaliber.frontend.hud.HudFacade;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;

/**
 * Tutorial Step 1: Establishes the narrative premise right after the slow spawn.
 */
public class DialogueStep implements TutorialStepState {

    private static final String[] SPEAKERS = new String[] {
        "SYSTEM // CALIBRATION",
        "TIAN",
        "SYSTEM // CALIBRATION"
    };

    private static final String[] LINES = new String[] {
        "NEURAL LINK ESTABLISHED. TIAN HAS BEEN DIGITIZED INTO THE COLOR CALIBER GRID.",
        "MY BODY... IT'S PIXELATED?! WHERE AM I? WHAT IS THIS PLACE?",
        "WELCOME, TIAN. COMPLETE THIS QUICK CALIBRATION TO ENTER LEVEL 1."
    };

    private int lineIndex = 0;

    @Override
    public void enter(TutorialState context) {
        lineIndex = 0;
        HudFacade hud = context.getGameManager().getHudFacade();
        hud.clearTutorialObjectiveHint();
        showCurrentLine(hud);
        context.getGameManager().updateWaveCountdownText("STEP 1 / 6");
    }

    private void showCurrentLine(HudFacade hud) {
        hud.showDialogue(
            SPEAKERS[lineIndex],
            LINES[lineIndex],
            "",
            "STEP 1 / 6 (" + (lineIndex + 1) + "/" + LINES.length + ")",
            true
        );
    }

    @Override
    public void update(TutorialState context, float delta) {
    }

    @Override
    public void handleInput(TutorialState context) {
        if (Gdx.input == null) {
            return;
        }
        boolean advancePressed = Gdx.input.isKeyJustPressed(Input.Keys.SPACE)
            || Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
            || Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);

        if (!advancePressed) {
            return;
        }

        HudFacade hud = context.getGameManager().getHudFacade();
        if (!hud.isDialogueTypingComplete()) {
            hud.finishDialogueTyping();
            return;
        }

        lineIndex++;
        if (lineIndex < LINES.length) {
            showCurrentLine(hud);
        } else {
            context.setStepState(new MovementStep());
        }
    }

    @Override
    public void exit(TutorialState context) {
    }

    @Override
    public boolean allowPlayerMovement() {
        return false;
    }

    @Override
    public boolean allowPlayerShooting() {
        return false;
    }

    @Override
    public boolean allowPlayerDash() {
        return false;
    }
}
