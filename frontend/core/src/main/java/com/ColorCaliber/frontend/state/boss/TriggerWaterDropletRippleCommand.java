package com.ColorCaliber.frontend.state.boss;

import com.ColorCaliber.frontend.grid.ColourGridArena;
import com.ColorCaliber.frontend.manager.GameManager;

/**
 * Command pattern action that triggers a Level 3 style expanding concentric
 * water droplet ripple on the isometric floor grid during the Boss fight.
 */
public class TriggerWaterDropletRippleCommand {

    private final int originCol;
    private final int originRow;

    public TriggerWaterDropletRippleCommand(int originCol, int originRow) {
        this.originCol = originCol;
        this.originRow = originRow;
    }

    public void execute(GameManager gameManager) {
        if (gameManager == null || gameManager.getGridArena() == null) {
            return;
        }
        ColourGridArena arena = gameManager.getGridArena();
        arena.triggerBossWaterDropletRipple(originCol, originRow);
    }
}
