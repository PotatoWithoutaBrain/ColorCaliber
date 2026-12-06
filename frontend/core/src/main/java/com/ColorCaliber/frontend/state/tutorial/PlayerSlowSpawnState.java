package com.ColorCaliber.frontend.state.tutorial;

import com.ColorCaliber.frontend.animation.DirectionalAnimation;
import com.ColorCaliber.frontend.entity.Player;
import com.ColorCaliber.frontend.grid.ColourGridArena;
import com.ColorCaliber.frontend.grid.GridCell;
import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.manager.GameManager;
import com.ColorCaliber.frontend.state.pacing.EnemyDropEffect;
import com.badlogic.gdx.math.MathUtils;

/**
 * Slow (~2.4s) synthwave materialization sequence for the protagonist entering the arena:
 * descends inside a glowing cyan/magenta vertical light column onto the starting green pad,
 * triggers an isometric shockwave ring + camera shake on touchdown, and holds a ready pose
 * before starting Step 1 of the tutorial.
 */
public class PlayerSlowSpawnState implements TutorialStepState {

    private static final float DROP_HEIGHT = 520f;
    private static final float DROP_DURATION = 2.4f;
    private static final float READY_POSE_DURATION = 0.65f;

    private float elapsed;
    private boolean landed;
    private float postLandTimer;

    @Override
    public void enter(TutorialState context) {
        this.elapsed = 0f;
        this.landed = false;
        this.postLandTimer = 0f;

        GameManager gm = context.getGameManager();
        Player player = gm.getPlayer();
        ColourGridArena arena = gm.getGridArena();

        // Position player on the bottom green corner safe pad (col 2, row 2)
        GridCell spawnCell = arena.getCell(2, 2);
        float spawnX = spawnCell != null ? (spawnCell.getIsoX() - player.getWidth() * 0.5f) : (GameManager.ARENA_WIDTH * 0.5f - 16f);
        float spawnY = spawnCell != null ? (spawnCell.getIsoY() - 4f) : 180f;
        player.reset(spawnX, spawnY);
        player.setDropOffsetY(DROP_HEIGHT);
        player.setSpawnTintActive(true);
        if (player.getDirectionalAnimation() != null) {
            player.getDirectionalAnimation().setFacing(DirectionalAnimation.Direction.DOWN);
            player.getDirectionalAnimation().setMoving(false);
        }

        EnemyDropEffect spawnEffect = new EnemyDropEffect(
            player.getCenterX(),
            player.getY() + 4f,
            44f,
            DROP_DURATION
        );
        context.setPlayerSpawnEffect(spawnEffect);
        gm.getHudFacade().hideDialogue();
        gm.getHudFacade().setTutorialObjectiveHint("MATERIALIZING TIAN INTO THE GRID...");
        gm.updateWaveCountdownText("CALIBRATION // SPAWN");
    }

    @Override
    public void update(TutorialState context, float delta) {
        GameManager gm = context.getGameManager();
        Player player = gm.getPlayer();
        EnemyDropEffect effect = context.getPlayerSpawnEffect();

        if (!landed) {
            elapsed += delta;
            float progress = MathUtils.clamp(elapsed / DROP_DURATION, 0f, 1f);
            // Smooth cubic deceleration into touchdown
            float eased = 1f - (1f - progress) * (1f - progress) * (1f - progress);
            player.setDropOffsetY(DROP_HEIGHT * (1f - eased));

            if (player.getDirectionalAnimation() != null) {
                player.getDirectionalAnimation().update(delta * 0.45f, 0f, 0f, 0f, -1f);
            }
            if (effect != null) {
                effect.update(delta);
            }

            if (progress >= 1f) {
                landed = true;
                postLandTimer = 0f;
                player.setDropOffsetY(0f);
                player.setSpawnTintActive(false);
                if (effect != null) {
                    effect.onTouchdown();
                }
                gm.setCameraShakeIntensity(5.5f);
                AudioManager.getInstance().playUpgradeSound();
            }
            return;
        }

        postLandTimer += delta;
        float shakeDecay = Math.max(0f, 5.5f * (1f - postLandTimer / 0.35f));
        gm.setCameraShakeIntensity(shakeDecay);

        if (player.getDirectionalAnimation() != null) {
            player.getDirectionalAnimation().update(delta, 0f, 0f, 0f, -1f);
        }
        if (effect != null) {
            effect.update(delta);
        }

        if (postLandTimer >= READY_POSE_DURATION) {
            gm.setCameraShakeIntensity(0f);
            context.setPlayerSpawnEffect(null);
            context.setStepState(new DialogueStep());
        }
    }

    @Override
    public void handleInput(TutorialState context) {
    }

    @Override
    public void exit(TutorialState context) {
        Player player = context.getGameManager().getPlayer();
        player.setDropOffsetY(0f);
        player.setSpawnTintActive(false);
        context.getGameManager().setCameraShakeIntensity(0f);
        context.setPlayerSpawnEffect(null);
    }

    @Override
    public boolean allowPlayerMovement() {
        return false;
    }

    @Override
    public boolean allowPlayerShooting() {
        return false;
    }

    @Override
    public boolean allowPlayerDash() {
        return false;
    }
}
