package com.ColorCaliber.frontend.state.tutorial;

import com.ColorCaliber.frontend.entity.Enemy;
import com.ColorCaliber.frontend.entity.Enemy.EnemyType;
import com.ColorCaliber.frontend.entity.Player;
import com.ColorCaliber.frontend.grid.GridCell;
import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.manager.GameManager;
import com.ColorCaliber.frontend.state.pacing.EnemySpawnSpec;

import java.util.Collections;

/**
 * Tutorial Step 6: Final live combat check for Tian against 1 Ziplock drone dropped in
 * with the synthwave drop + taunt entrance, then transitions immediately into Level 1.
 */
public class PracticeCombatStep extends BriefedTutorialStepState {

    private boolean enemySpawned;

    @Override
    public void enter(TutorialState context) {
        GameManager gm = context.getGameManager();
        Player player = gm.getPlayer();
        player.chooseSimpleWeapon();
        player.heal(Player.MAX_LIVES);

        gm.getEnemyPool().freeAll();
        gm.getBulletPool().freeAll();
        gm.getLevelPacingController().reset();
        enemySpawned = false;

        startBriefing(
            context,
            "SYSTEM // FIRST ENEMY DEMO",
            "FINAL CHECK, TIAN: DEFEAT THIS TRAINING DRONE USING MOVEMENT, [SPACE] DASH, AND YOUR PRIMARY GUN — THEN LEVEL 1 BEGINS!",
            "STEP 6 / 6",
            "OBJECTIVE: DEFEAT THE TRAINING DRONE"
        );
    }

    @Override
    protected void onBriefingDismissed(TutorialState context) {
        GameManager gm = context.getGameManager();
        GridCell spawnCell = gm.getGridArena().getCell(12, 12);
        float spawnX = spawnCell != null ? (spawnCell.getIsoX() - 20f) : GameManager.ARENA_WIDTH * 0.5f;
        float spawnY = spawnCell != null ? (spawnCell.getIsoY() - 4f) : 520f;

        gm.getLevelPacingController().spawnWaveWithDropAndTaunt(
            Collections.singletonList(new EnemySpawnSpec(EnemyType.SHOOTER, spawnX, spawnY))
        );
        enemySpawned = true;
    }

    @Override
    public void update(TutorialState context, float delta) {
        if (isBriefing() || !enemySpawned) {
            return;
        }
        GameManager gm = context.getGameManager();
        gm.getLevelPacingController().update(delta);

        boolean anyAlive = false;
        for (int i = 0; i < gm.getEnemyPool().getActiveObjects().size(); i++) {
            Enemy e = gm.getEnemyPool().getActiveObjects().get(i);
            if (e.isActive() && !e.isDying()) {
                anyAlive = true;
                break;
            }
        }
        if (!anyAlive && gm.getEnemyPool().getActiveCount() == 0) {
            gm.getBulletPool().freeAll();
            AudioManager.getInstance().playUpgradeSound();
            context.finishTutorialAndStartLevel1();
        }
    }

    @Override
    public void exit(TutorialState context) {
        context.getGameManager().getLevelPacingController().reset();
        context.getGameManager().getEnemyPool().freeAll();
        context.getGameManager().getBulletPool().freeAll();
    }
}
