package com.ColorCaliber.frontend.state.tutorial;

import com.ColorCaliber.frontend.hud.HudFacade;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;

/**
 * Shared base state for interactive tutorial steps: displays the retrowave dialogue box
 * during explanation with player actions locked, then hides it and shows a compact
 * top-center objective hint once dismissed so the isometric arena stays unobstructed.
 */
public abstract class BriefedTutorialStepState implements TutorialStepState {

    private boolean briefing = true;

    protected void startBriefing(TutorialState context, String speaker, String message,
                                 String stepLabel, String initialObjectiveHint) {
        this.briefing = true;
        HudFacade hud = context.getGameManager().getHudFacade();
        hud.setTutorialObjectiveHint(initialObjectiveHint);
        hud.showDialogue(speaker, message, "", stepLabel, true);
        context.getGameManager().updateWaveCountdownText(stepLabel);
    }

    protected void updateObjectiveHint(TutorialState context, String objectiveHint) {
        context.getGameManager().getHudFacade().setTutorialObjectiveHint(objectiveHint);
    }

    protected boolean isBriefing() {
        return briefing;
    }

    protected void onBriefingDismissed(TutorialState context) {
    }

    @Override
    public final void handleInput(TutorialState context) {
        if (!briefing || Gdx.input == null) {
            return;
        }
        boolean dismissPressed = Gdx.input.isKeyJustPressed(Input.Keys.SPACE)
            || Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
            || Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        if (!dismissPressed) {
            return;
        }

        HudFacade hud = context.getGameManager().getHudFacade();
        if (!hud.isDialogueTypingComplete()) {
            hud.finishDialogueTyping();
            return;
        }

        briefing = false;
        hud.hideDialogue();
        onBriefingDismissed(context);
    }

    @Override
    public final boolean allowPlayerMovement() {
        return !briefing && allowMovementDuringTask();
    }

    @Override
    public final boolean allowPlayerShooting() {
        return !briefing && allowShootingDuringTask();
    }

    @Override
    public final boolean allowPlayerDash() {
        return !briefing && allowDashDuringTask();
    }

    protected boolean allowMovementDuringTask() {
        return true;
    }

    protected boolean allowShootingDuringTask() {
        return true;
    }

    protected boolean allowDashDuringTask() {
        return true;
    }
}
