package com.ColorCaliber.frontend.entity;

import com.ColorCaliber.frontend.animation.EnemySpriteAnimation;
import com.ColorCaliber.frontend.animation.EnemySpriteAnimation.AnimState;
import com.ColorCaliber.frontend.animation.EnemySpriteAnimation.Direction;

/**
 * Concrete {@link EnemyEntranceState} played upon landing: faces the player and
 * loops the enemy's dedicated taunting sprite animation while invulnerable and non-attacking.
 */
public class EnemyEntranceTauntState implements EnemyEntranceState {

    @Override
    public void enter(Enemy enemy) {
        enemy.setDropOffsetY(0f);
        EnemySpriteAnimation anim = enemy.getSpriteAnimation();
        if (anim != null) {
            anim.setFacing(Direction.DOWN);
            if (anim.hasDedicatedState(AnimState.TAUNTING)) {
                anim.playState(AnimState.TAUNTING);
            } else {
                anim.playState(AnimState.RUNNING);
            }
        }
    }

    @Override
    public void update(Enemy enemy, float delta, Player player) {
        EnemySpriteAnimation anim = enemy.getSpriteAnimation();
        if (anim != null) {
            if (player != null) {
                float dx = player.getCenterX() - enemy.getCenterX();
                float dy = player.getCenterY() - enemy.getCenterY();
                // Keep facing roughly toward the player during the taunt
                if (!anim.hasDedicatedState(AnimState.TAUNTING)) {
                    anim.setFacingFromVector(dx, dy);
                }
            }
            anim.update(delta);
        }
    }

    @Override
    public void exit(Enemy enemy) {
        EnemySpriteAnimation anim = enemy.getSpriteAnimation();
        if (anim != null) {
            anim.playState(AnimState.RUNNING);
        }
    }
}
