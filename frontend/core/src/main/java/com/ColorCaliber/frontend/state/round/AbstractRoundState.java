package com.ColorCaliber.frontend.state.round;

import com.ColorCaliber.frontend.entity.Player;
import com.ColorCaliber.frontend.grid.ColourGridArena;
import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.manager.GameManager;

/**
 * Base class providing shared setup and wave delegation for concrete round states.
 */
public abstract class AbstractRoundState implements RoundState {

    @Override
    public void enter(RoundManager context, boolean triggerWallBanner) {
        GameManager gm = context.getGameManager();
        Player player = gm.getPlayer();
        ColourGridArena gridArena = gm.getGridArena();

        gm.resetRoundProgress();
        gm.getBulletPool().freeAll();
        gm.getEnemyPool().freeAll();

        gm.getBeatTracker().setBpm(getBpm());
        AudioManager.getInstance().playMusic(getMusicPath(), true);
        gridArena.generatePatternForRound(getRoundNumber(), player.getCenterX(), player.getCenterY());

        if (triggerWallBanner) {
            gridArena.getDotMatrixWalls().triggerLevelUp(getRoundNumber(), shouldActivateWallShips());
        } else if (shouldActivateWallShips()) {
            gridArena.getDotMatrixWalls().setSpaceshipsActive(true);
        } else {
            gridArena.getDotMatrixWalls().reset();
        }

        context.getWaveManager().startForRound(getRoundNumber());
    }

    @Override
    public void update(RoundManager context, float delta) {
        context.getWaveManager().update(delta);
    }

    @Override
    public void exit(RoundManager context) {
    }

    protected void transitionToNextRound(RoundManager context, RoundState nextRound) {
        GameManager gm = context.getGameManager();
        gm.getPlayer().heal(100f);
        context.setState(nextRound, true);
        AudioManager.getInstance().playUpgradeSound();
        gm.showNotification(nextRound.getAdvanceNotification(), nextRound.getAdvanceNotificationDuration());
    }
}
