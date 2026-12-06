package com.ColorCaliber.frontend.state.tutorial;

import com.ColorCaliber.frontend.grid.ColourGridArena;
import com.ColorCaliber.frontend.grid.GridCell;
import com.ColorCaliber.frontend.grid.GridType;
import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.manager.GameManager;

import java.util.List;

/**
 * Tutorial Step 5: Explains Tian's 5 Hearts (10 Health, 1 damage per bullet or red tile hit),
 * Blue Diamonds (+100 Score), and Pink -> Red floor telegraphs.
 */
public class HazardAndDiamondStep extends BriefedTutorialStepState {

    private static final int[][] PREVIEW_TILES = new int[][] {
        { 13, 13 }, { 14, 13 }, { 13, 14 }, { 14, 14 }
    };

    private int collectedCount = 0;
    private float telegraphTimer = 0f;

    @Override
    public void enter(TutorialState context) {
        GameManager gm = context.getGameManager();
        ColourGridArena arena = gm.getGridArena();

        List<TutorialDiamond> diamonds = context.getDiamonds();
        diamonds.clear();
        diamonds.add(TutorialPropFactory.createDiamond(arena, 6, 11));
        diamonds.add(TutorialPropFactory.createDiamond(arena, 12, 8));

        collectedCount = 0;
        telegraphTimer = 0f;
        startBriefing(
            context,
            "SYSTEM // VITALITY & HAZARDS",
            "TOP-LEFT SHOWS TIAN'S 5 HEARTS (10 HEALTH) — EVERY BULLET OR RED TILE HIT DEALS 1 DAMAGE! COLLECT BLUE DIAMONDS (+100 SCORE) AND WATCH PINK -> RED WARNINGS!",
            "STEP 5 / 6",
            "OBJECTIVE: COLLECT BLUE DIAMONDS [0 / 2]"
        );
    }

    @Override
    public void update(TutorialState context, float delta) {
        GameManager gm = context.getGameManager();
        ColourGridArena arena = gm.getGridArena();

        // Cycle harmless floor telegraph preview on corner patch so player sees Light Pink -> Pink -> Red
        telegraphTimer = (telegraphTimer + delta) % 2.4f;
        GridType previewType;
        if (telegraphTimer < 0.7f) {
            previewType = GridType.LIGHT_PINK;
        } else if (telegraphTimer < 1.3f) {
            previewType = GridType.PINK;
        } else if (telegraphTimer < 1.9f) {
            previewType = GridType.RED;
        } else {
            previewType = GridType.NORMAL;
        }
        for (int[] coord : PREVIEW_TILES) {
            GridCell cell = arena.getCell(coord[0], coord[1]);
            if (cell != null) {
                cell.setCurrentType(previewType);
            }
        }

        if (isBriefing()) {
            return;
        }

        List<TutorialDiamond> diamonds = context.getDiamonds();
        for (int i = 0; i < diamonds.size(); i++) {
            TutorialDiamond d = diamonds.get(i);
            if (d.updateAndCheckCollect(delta, gm.getPlayer())) {
                collectedCount++;
                AudioManager.getInstance().playUpgradeSound();
                gm.getHudListener().onDiamondsChanged(collectedCount);
                gm.getHudListener().onScoreChanged(collectedCount * 100L);
                updateObjectiveHint(context, "OBJECTIVE: COLLECT BLUE DIAMONDS [" + collectedCount + " / 2]");
            }
        }

        if (collectedCount >= diamonds.size()) {
            context.setStepState(new PracticeCombatStep());
        }
    }

    @Override
    public void exit(TutorialState context) {
        ColourGridArena arena = context.getGameManager().getGridArena();
        for (int[] coord : PREVIEW_TILES) {
            GridCell cell = arena.getCell(coord[0], coord[1]);
            if (cell != null) {
                cell.revertToBaseType();
            }
        }
        context.getDiamonds().clear();
    }
}
