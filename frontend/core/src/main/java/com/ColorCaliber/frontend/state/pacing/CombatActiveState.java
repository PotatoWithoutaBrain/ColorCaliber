package com.ColorCaliber.frontend.state.pacing;

import com.ColorCaliber.frontend.entity.Enemy;
import com.ColorCaliber.frontend.entity.Player;
import com.ColorCaliber.frontend.manager.GameManager;

import java.util.List;

/**
 * Phase 4 (terminal) of the level pacing state machine:
 * Releases all enemies from their entrance taunt state into active AI/firing,
 * activates floor hazards and wall ships (if applicable), unsubscribes the pacing
 * controller from beat events, and notifies {@link com.ColorCaliber.frontend.hud.HudFacade}
 * via {@link com.ColorCaliber.frontend.hud.HudEventListener} that combat is live.
 */
public class CombatActiveState implements LevelIntroState {

    @Override
    public void enter(LevelPacingController context) {
        context.unsubscribeFromBeats();
        context.clearCommands();

        GameManager gm = context.getGameManager();
        Player player = gm.getPlayer();

        // Release all enemies from taunt/drop entrance into active combat
        List<Enemy> enemies = gm.getEnemyPool().getActiveObjects();
        for (int i = 0; i < enemies.size(); i++) {
            Enemy enemy = enemies.get(i);
            if (enemy.isActive() && enemy.isInEntrance()) {
                enemy.exitEntranceState();
            }
        }

        // Enable floor hazards, pattern stepping, and spawn diamonds
        gm.getGridArena().activateCombatAfterIntro(player.getCenterX(), player.getY() + 4f);

        // Activate Level 5 space-invader wall ships now that combat is live
        if (context.shouldActivateWallShips()) {
            gm.getGridArena().getDotMatrixWalls().setSpaceshipsActive(true);
        }

        // Notify HUD that combat is live
        gm.notifyWaveChanged();
        if (gm.getHudListener() != null) {
            gm.getHudListener().onCombatLive(context.getRoundNumber(), gm.getCurrentWaveLabel());
        }
    }

    @Override
    public void update(LevelPacingController context, float delta) {
        // Active combat is driven by GameManager and RoundManager/WaveManager
    }

    @Override
    public void onBeat(LevelPacingController context, int beatIndex, float bpm) {
        // Unsubscribed from BeatTracker during active combat
    }

    @Override
    public void exit(LevelPacingController context) {
    }

    @Override
    public boolean isCombatActive() {
        return true;
    }

    @Override
    public String getPhaseLabel() {
        return "COMBAT_ACTIVE";
    }
}
