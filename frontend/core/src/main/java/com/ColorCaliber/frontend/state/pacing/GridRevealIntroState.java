package com.ColorCaliber.frontend.state.pacing;

import com.ColorCaliber.frontend.grid.ColourGridArena;
import com.ColorCaliber.frontend.grid.GridCoord;
import com.ColorCaliber.frontend.grid.LevelGridPattern;
import com.ColorCaliber.frontend.manager.GameManager;

import java.util.List;

/**
 * Phase 2 of the level intro sequence:
 * Reveals the level's floor grid pattern incrementally in strict lockstep with the
 * soundtrack's BPM counter using a {@link GridRevealStrategy} and {@link IntroCueCommand} queue.
 * Floor hazards remain non-lethal until combat begins.
 */
public class GridRevealIntroState implements LevelIntroState {

    private int settleBeatsRemaining;
    private boolean allBatchesDispatched;

    @Override
    public void enter(LevelPacingController context) {
        this.settleBeatsRemaining = 1;
        this.allBatchesDispatched = false;

        GameManager gm = context.getGameManager();
        ColourGridArena arena = gm.getGridArena();
        int round = context.getRoundNumber();

        gm.updateWaveCountdownText("INITIALIZING GRID...");
        arena.triggerColorfulWaveFlash(round == 1 ? 0.85f : 0.45f);

        GridRevealStrategy strategy = selectStrategyForRound(round);
        LevelGridPattern patternSnapshot = arena.createGridPatternSnapshot();
        List<List<GridCoord>> batches = strategy.orderTilesForReveal(patternSnapshot);

        context.clearCommands();
        for (int i = 0; i < batches.size(); i++) {
            boolean isFinalBatch = (i == batches.size() - 1);
            boolean accentFlash = (i == 0 || isFinalBatch);
            context.enqueueCommand(new RevealTileBatchCommand(batches.get(i), accentFlash));
        }

        // Execute the first batch immediately if desired? No — wait for beat events so
        // every single reveal step locks tightly to the soundtrack's BPM!
        if (batches.isEmpty()) {
            allBatchesDispatched = true;
        }
    }

    private GridRevealStrategy selectStrategyForRound(int roundNumber) {
        switch (Math.max(1, roundNumber) % 3) {
            case 1:
                return new RippleOutRevealStrategy();
            case 2:
                return new SweepDiagonalRevealStrategy();
            case 0:
            default:
                return new CheckerboardBeatRevealStrategy();
        }
    }

    @Override
    public void update(LevelPacingController context, float delta) {
        // Driven purely by BPM beat events; GridCell animations update inside ColourGridArena.update()
    }

    @Override
    public void onBeat(LevelPacingController context, int beatIndex, float bpm) {
        if (context.hasPendingCommands()) {
            context.executeNextBeatCommand();
            if (!context.hasPendingCommands()) {
                allBatchesDispatched = true;
            }
            return;
        }

        if (allBatchesDispatched) {
            settleBeatsRemaining--;
            if (settleBeatsRemaining <= 0) {
                if (context.getRoundNumber() >= 5) {
                    context.setState(new BossWarningIntroState());
                } else {
                    context.setState(new EnemyDropIntroState());
                }
            }
        }
    }

    @Override
    public void exit(LevelPacingController context) {
        context.clearCommands();
        context.getGameManager().getGridArena().revealAllImmediately();
    }

    @Override
    public boolean isCombatActive() {
        return false;
    }

    @Override
    public String getPhaseLabel() {
        return "GRID_REVEAL";
    }
}
