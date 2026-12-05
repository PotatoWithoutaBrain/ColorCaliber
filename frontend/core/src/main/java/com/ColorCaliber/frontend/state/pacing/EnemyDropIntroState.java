package com.ColorCaliber.frontend.state.pacing;

import com.ColorCaliber.frontend.entity.Enemy;
import com.ColorCaliber.frontend.manager.GameManager;

import java.util.List;

/**
 * Phase 3 of the level intro sequence:
 * Drops the wave's enemies from above onto their isometric target tiles accompanied by
 * synthwave vertical light beams and expanding neon touchdown rings. Upon landing, each
 * enemy enters {@link com.ColorCaliber.frontend.entity.EnemyEntranceTauntState} and plays
 * its taunting animation for a beat-synced duration before combat goes live.
 */
public class EnemyDropIntroState implements LevelIntroState {

    private static final int TAUNT_BEATS_AFTER_LANDING = 2;

    private boolean allDropsSpawned;
    private boolean allEnemiesLanded;
    private int tauntBeatsElapsed;

    @Override
    public void enter(LevelPacingController context) {
        this.allDropsSpawned = false;
        this.allEnemiesLanded = false;
        this.tauntBeatsElapsed = 0;

        GameManager gm = context.getGameManager();
        int round = context.getRoundNumber();
        gm.updateWaveCountdownText("HOSTILES INBOUND!");

        List<EnemySpawnSpec> specs = gm.getWaveManager().prepareInitialWaveSpecs(round);
        context.clearCommands();

        float secondsPerBeat = Math.max(0.25f, gm.getBeatTracker().getSecondsPerBeat());
        float dropDuration = Math.min(0.68f, secondsPerBeat * 1.05f);

        if (specs.isEmpty()) {
            allDropsSpawned = true;
            allEnemiesLanded = true;
            return;
        }

        // Enqueue a dramatic beat-synced drop command for the formation (with a stage flash cue)
        context.enqueueCommand(new SpawnEnemyDropCommand(specs, dropDuration));
        context.enqueueCommand(new TriggerSynthwaveFlashCommand(0.32f));
    }

    @Override
    public void update(LevelPacingController context, float delta) {
        if (allDropsSpawned && !allEnemiesLanded) {
            if (areAllActiveEnemiesLanded(context)) {
                allEnemiesLanded = true;
            }
        }
    }

    @Override
    public void onBeat(LevelPacingController context, int beatIndex, float bpm) {
        if (!allDropsSpawned && context.hasPendingCommands()) {
            // Spawn enemies on the very first beat of this phase
            context.executeNextBeatCommand();
            allDropsSpawned = true;
            return;
        }

        // Execute any follow-up accent flash command once enemies have landed
        if (!allEnemiesLanded) {
            if (areAllActiveEnemiesLanded(context)) {
                allEnemiesLanded = true;
            } else {
                return;
            }
        }

        if (context.hasPendingCommands()) {
            context.executeNextBeatCommand();
        }

        tauntBeatsElapsed++;
        if (tauntBeatsElapsed >= TAUNT_BEATS_AFTER_LANDING) {
            context.setState(new CombatActiveState());
        }
    }

    private boolean areAllActiveEnemiesLanded(LevelPacingController context) {
        List<Enemy> enemies = context.getGameManager().getEnemyPool().getActiveObjects();
        for (int i = 0; i < enemies.size(); i++) {
            Enemy enemy = enemies.get(i);
            if (enemy.isActive() && enemy.isDropping()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void exit(LevelPacingController context) {
        context.clearCommands();
    }

    @Override
    public boolean isCombatActive() {
        return false;
    }

    @Override
    public String getPhaseLabel() {
        return "ENEMY_DROP_TAUNT";
    }
}
