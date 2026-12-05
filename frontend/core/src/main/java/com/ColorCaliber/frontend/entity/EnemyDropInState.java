package com.ColorCaliber.frontend.entity;

import com.ColorCaliber.frontend.animation.EnemySpriteAnimation;
import com.ColorCaliber.frontend.animation.EnemySpriteAnimation.AnimState;
import com.ColorCaliber.frontend.animation.EnemySpriteAnimation.Direction;
import com.badlogic.gdx.math.MathUtils;

/**
 * Concrete {@link EnemyEntranceState} that drops an enemy from above the screen
 * down onto its target isometric tile, then transitions into {@link EnemyEntranceTauntState}.
 */
public class EnemyDropInState implements EnemyEntranceState {

    private final float startHeight;
    private final float duration;
    private final Runnable onTouchdown;
    private float elapsed;
    private boolean landed;

    public EnemyDropInState(float startHeight, float duration, Runnable onTouchdown) {
        this.startHeight = Math.max(80f, startHeight);
        this.duration = Math.max(0.15f, duration);
        this.onTouchdown = onTouchdown;
        this.elapsed = 0f;
        this.landed = false;
    }

    @Override
    public void enter(Enemy enemy) {
        this.elapsed = 0f;
        this.landed = false;
        enemy.setDropOffsetY(startHeight);
        EnemySpriteAnimation anim = enemy.getSpriteAnimation();
        if (anim != null) {
            anim.setFacing(Direction.DOWN);
            anim.playState(AnimState.RUNNING);
        }
    }

    @Override
    public void update(Enemy enemy, float delta, Player player) {
        if (landed) {
            return;
        }
        elapsed += delta;
        float progress = MathUtils.clamp(elapsed / duration, 0f, 1f);
        // Ease-in cubic fall for dramatic high-velocity touchdown
        float eased = progress * progress * progress;
        enemy.setDropOffsetY(startHeight * (1f - eased));

        EnemySpriteAnimation anim = enemy.getSpriteAnimation();
        if (anim != null) {
            anim.update(delta * 0.5f);
        }

        if (progress >= 1f) {
            landed = true;
            enemy.setDropOffsetY(0f);
            if (onTouchdown != null) {
                onTouchdown.run();
            }
            enemy.enterEntranceTaunt();
        }
    }

    @Override
    public void exit(Enemy enemy) {
        enemy.setDropOffsetY(0f);
    }

    public float getProgress() {
        return MathUtils.clamp(elapsed / duration, 0f, 1f);
    }
}
