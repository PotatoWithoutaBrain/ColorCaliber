package com.ColorCaliber.frontend.state.round;

import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.manager.GameManager;

/**
 * Base class providing shared setup and wave delegation for concrete round states.
 */
public abstract class AbstractRoundState implements RoundState {

    @Override
    public void enter(RoundManager context, boolean triggerWallBanner) {
        GameManager gm = context.getGameManager();

        gm.resetRoundProgress();
        gm.getBulletPool().freeAll();
        gm.getEnemyPool().freeAll();

        gm.getBeatTracker().setBpm(getBpm());
        AudioManager.getInstance().playMusic(getMusicPath(), true);

        // Stage the wave label without spawning enemies yet, then drive the
        // 4-stage beat-synchronized intro via LevelPacingController.
        context.getWaveManager().prepareForRoundIntro(getRoundNumber());
        gm.getLevelPacingController().startLevelIntro(getRoundNumber(), shouldActivateWallShips());
    }

    @Override
    public void update(RoundManager context, float delta) {
        if (!context.getGameManager().getLevelPacingController().isCombatActive()) {
            return;
        }
        context.getWaveManager().update(delta);
    }

    @Override
    public void exit(RoundManager context) {
    }

    protected void transitionToNextRound(final RoundManager context, final RoundState nextRound) {
        final GameManager gm = context.getGameManager();
        final int completedRound = getRoundNumber();

        Runnable advanceAction = new Runnable() {
            @Override
            public void run() {
                gm.getPlayer().heal(2f);
                context.setState(nextRound, true);
                AudioManager.getInstance().playUpgradeSound();
                gm.showNotification(nextRound.getAdvanceNotification(), nextRound.getAdvanceNotificationDuration());
            }
        };

        // Open the Armory Shop after Round 2 (25d weapons) and when entering Round 4 (after Round 3, 30d DoT UPGRADE)
        if (completedRound == 2) {
            gm.openIntermissionShop(2, advanceAction);
        } else if (completedRound == 3) {
            gm.openIntermissionShop(4, advanceAction);
        } else {
            advanceAction.run();
        }
    }
}
