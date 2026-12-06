package com.ColorCaliber.frontend.state.tutorial;

import com.ColorCaliber.frontend.entity.Player;
import com.ColorCaliber.frontend.grid.ColourGridArena;
import com.ColorCaliber.frontend.hud.HudFacade;
import com.ColorCaliber.frontend.manager.GameManager;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;

/**
 * Interactive Tutorial Step inserted after DashStep:
 * Simulates half-heart damage (3.5 / 4 hearts), spawns 1 Teal Life Tile at the center,
 * and confirms restoration before advancing to the next tutorial stage.
 */
public class HealthTileTutorialStep implements TutorialStepState {

    private enum Phase {
        INTRO_DIALOGUE,
        COLLECT_TILE,
        COMPLETE_DIALOGUE
    }

    private Phase phase = Phase.INTRO_DIALOGUE;

    @Override
    public void enter(TutorialState context) {
        this.phase = Phase.INTRO_DIALOGUE;
        GameManager gm = context.getGameManager();
        Player player = gm.getPlayer();
        HudFacade hud = gm.getHudFacade();

        // Artificially set Tian to 4.5 hearts (9 / 10 life units)
        player.setLives(Player.MAX_LIVES - 1);

        hud.setTutorialObjectiveHint("OBJECTIVE: STEP ON THE TEAL LIFE TILE AT CENTER");
        hud.showDialogue(
            "SYSTEM // VITALITY RECOVERY",
            "SYSTEM: CRITICAL DAMAGE SIMULATED. TIAN, SECURE THE TEAL TILE ON THE GRID TO RESTORE HALF A HEART!",
            "",
            "STEP 5 / 7",
            true
        );
        gm.updateWaveCountdownText("STEP 5 / 7");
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
        if (phase == Phase.INTRO_DIALOGUE) {
            if (!hud.isDialogueTypingComplete()) {
                hud.finishDialogueTyping();
                return;
            }
            hud.hideDialogue();
            ColourGridArena arena = context.getGameManager().getGridArena();
            arena.getTealLifeTileSpawner().spawnAt(arena, arena.getCols() / 2, arena.getRows() / 2);
            phase = Phase.COLLECT_TILE;
        } else if (phase == Phase.COMPLETE_DIALOGUE) {
            if (!hud.isDialogueTypingComplete()) {
                hud.finishDialogueTyping();
                return;
            }
            hud.hideDialogue();
            context.setStepState(new HazardAndDiamondStep());
        }
    }

    @Override
    public void update(TutorialState context, float delta) {
        if (phase != Phase.COLLECT_TILE) {
            return;
        }
        GameManager gm = context.getGameManager();
        ColourGridArena arena = gm.getGridArena();
        if (arena.getTealLifeTileSpawner().update(delta, arena, gm.getPlayer())) {
            phase = Phase.COMPLETE_DIALOGUE;
            HudFacade hud = gm.getHudFacade();
            hud.setTutorialObjectiveHint("PRESS [SPACE] OR CLICK TO CONTINUE");
            hud.showDialogue(
                "SYSTEM // VITALITY RESTORED",
                "CALIBRATION HEALTH RESTORED! NOTE: THESE SPAWN EVERY 6s IN THE ARENA WHEN CONSUMED",
                "",
                "STEP 5 / 7",
                true
            );
        }
    }

    @Override
    public void exit(TutorialState context) {
        context.getGameManager().getGridArena().getTealLifeTileSpawner().clearActiveTile();
    }

    @Override
    public boolean allowPlayerMovement() {
        return phase == Phase.COLLECT_TILE;
    }

    @Override
    public boolean allowPlayerShooting() {
        return false;
    }

    @Override
    public boolean allowPlayerDash() {
        return phase == Phase.COLLECT_TILE;
    }
}
