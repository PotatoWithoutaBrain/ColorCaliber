package com.ColorCaliber.frontend.state.boss;

import com.ColorCaliber.frontend.animation.EnemySpriteAnimation;
import com.ColorCaliber.frontend.animation.EnemySpriteAnimation.AnimState;
import com.ColorCaliber.frontend.animation.EnemySpriteAnimation.SpriteProfile;
import com.ColorCaliber.frontend.entity.BulletStyle;
import com.ColorCaliber.frontend.entity.Enemy;
import com.ColorCaliber.frontend.entity.Player;
import com.ColorCaliber.frontend.grid.GridCell;
import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.manager.GameManager;
import com.ColorCaliber.frontend.pool.BulletPool;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

/**
 * Hulkbuster (Phase 2: < 50% HP):
 * - Does NOT fly or walk continuously; stays planted in one place and moves by dashing (Band 0).
 * - Shooting Mega Beam (Band 1).
 * - Hulk Smash to ground creating a tiny pattern ripple (Band 2, ONLY used after half of Phase 2 HP is gone: <= 25% total HP).
 * - Flying Roll creating a circular Enemy 2 bullet pattern (Band 3).
 * - Dedicated death animation (Row 30).
 */
public class BossPhaseTwoEnragedState implements BossPhaseState {

    private enum Action {
        PLANTED_IDLE,
        DASHING,
        MEGA_BEAM_AIM,
        MEGA_BEAM_FIRE,
        HULK_SMASH,
        FLYING_ROLL
    }

    private static final Color ENEMY2_BULLET_COLOR = new Color(0.85f, 0.30f, 1.0f, 1f);
    private static final float IDLE_INTERVAL = 1.05f;
    private static final float DASH_DURATION = 0.42f;
    private static final float MEGA_BEAM_AIM_TIME = 0.85f;
    private static final float MEGA_BEAM_FIRE_TIME = 0.55f;
    private static final float MEGA_BEAM_LENGTH = 1500f;
    private static final float MEGA_BEAM_HALF_WIDTH = 28f;

    private Action action = Action.PLANTED_IDLE;
    private float actionTimer = 0.7f;
    private float phaseTimer = 0f;
    private int attackIndex = 0;

    private float dashStartX;
    private float dashStartY;
    private float dashTargetX;
    private float dashTargetY;

    private float beamAngleRad = 0f;
    private boolean beamDealtDamage = false;
    private boolean actionTriggered = false;
    private float spiralOffset = 0f;

    @Override
    public void enter(Enemy boss) {
        this.action = Action.PLANTED_IDLE;
        this.actionTimer = 0.7f;
        this.attackIndex = 0;

        EnemySpriteAnimation anim = boss.getSpriteAnimation();
        if (anim != null) {
            anim.setProfile(SpriteProfile.HULKBUSTER_BOSS);
            anim.playState(AnimState.RUNNING);
        }

        GameManager gm = GameManager.getInstance();
        AudioManager.getInstance().playBossEnrageSound();
        gm.showNotification("HULKBUSTER DEPLOYED! PHASE 2!", 2.8f);
        gm.getGridArena().triggerStageSynthwaveFlash(0.45f);
    }

    @Override
    public void update(Enemy boss, float delta, Player player, BulletPool bulletPool,
                       float arenaWidth, float arenaHeight, GameManager gameManager) {
        EnemySpriteAnimation anim = boss.getSpriteAnimation();
        float dx = player.getCenterX() - boss.getCenterX();
        float dy = player.getCenterY() - boss.getCenterY();

        if (action == Action.PLANTED_IDLE) {
            // Stays planted in one place, facing Tian
            if (anim != null) {
                anim.setFacingFromVector(dx, dy);
            }
            actionTimer -= delta;
            if (actionTimer <= 0f) {
                chooseNextAction(boss, player, gameManager);
            }
        } else if (action == Action.DASHING) {
            phaseTimer += delta;
            float t = MathUtils.clamp(phaseTimer / DASH_DURATION, 0f, 1f);
            float ease = t * (2f - t);
            boss.setPosition(
                MathUtils.lerp(dashStartX, dashTargetX, ease),
                MathUtils.lerp(dashStartY, dashTargetY, ease)
            );
            if (anim != null) {
                anim.update(delta * 1.4f);
            }
            if (t >= 1f) {
                action = Action.PLANTED_IDLE;
                actionTimer = IDLE_INTERVAL;
            }
        } else if (action == Action.MEGA_BEAM_AIM) {
            if (anim != null) {
                anim.setFacingFromVector(MathUtils.cos(beamAngleRad), MathUtils.sin(beamAngleRad));
                anim.update(delta * 0.6f);
            }
            phaseTimer -= delta;
            if (phaseTimer <= 0f) {
                action = Action.MEGA_BEAM_FIRE;
                phaseTimer = MEGA_BEAM_FIRE_TIME;
                beamDealtDamage = false;
                AudioManager.getInstance().playEnemy3LaserSound();
                gameManager.setCameraShakeIntensity(5.5f);
            }
        } else if (action == Action.MEGA_BEAM_FIRE) {
            if (anim != null) {
                anim.update(delta * 1.4f);
            }
            if (!beamDealtDamage && !player.isDodgeRolling() && isPlayerHitByBeam(boss, player)) {
                player.takeDamage(4f); // 2 hearts (4 half-heart units)
                beamDealtDamage = true;
            }
            phaseTimer -= delta;
            if (phaseTimer <= 0f) {
                gameManager.setCameraShakeIntensity(0f);
                action = Action.PLANTED_IDLE;
                actionTimer = IDLE_INTERVAL;
            }
        } else if (action == Action.HULK_SMASH) {
            if (anim != null) {
                anim.update(delta);
            }
            if (!actionTriggered && (anim == null || anim.getCurrentAnimationProgress() >= 0.45f)) {
                actionTriggered = true;
                GridCell bossCell = gameManager.getGridArena().getCellAt(boss.getCenterX(), boss.getY() + 4f);
                int col = (bossCell != null) ? bossCell.getCol() : 9;
                int row = (bossCell != null) ? bossCell.getRow() : 9;
                new TriggerWaterDropletRippleCommand(col, row).execute(gameManager);
                AudioManager.getInstance().playBossRippleSound();
                gameManager.setCameraShakeIntensity(4.5f);
            }
            if (anim == null || anim.isCurrentAnimationFinished()) {
                gameManager.setCameraShakeIntensity(0f);
                action = Action.PLANTED_IDLE;
                actionTimer = IDLE_INTERVAL;
            }
        } else if (action == Action.FLYING_ROLL) {
            if (anim != null) {
                anim.update(delta * 1.2f);
            }
            if (!actionTriggered && (anim == null || anim.getCurrentAnimationProgress() >= 0.35f)) {
                actionTriggered = true;
                fireCircularEnemy2Pattern(boss, bulletPool, arenaWidth, arenaHeight);
            }
            if (anim == null || anim.isCurrentAnimationFinished()) {
                action = Action.PLANTED_IDLE;
                actionTimer = IDLE_INTERVAL;
            }
        }
    }

    private void chooseNextAction(Enemy boss, Player player, GameManager gameManager) {
        EnemySpriteAnimation anim = boss.getSpriteAnimation();
        float dx = player.getCenterX() - boss.getCenterX();
        float dy = player.getCenterY() - boss.getCenterY();

        // Hulk Smash only unlocks after half of Phase 2 HP is gone (<= 25% of total Boss HP)
        boolean smashUnlocked = boss.getHp() <= boss.getMaxHp() * 0.25f;
        int mod = smashUnlocked ? 4 : 3;
        int choice = attackIndex % mod;
        attackIndex++;

        if (choice == 0) {
            // Dash to a new tactical position around the arena
            action = Action.DASHING;
            phaseTimer = 0f;
            dashStartX = boss.getX();
            dashStartY = boss.getY();
            float angle = MathUtils.random(0f, MathUtils.PI2);
            float dist = MathUtils.random(150f, 240f);
            dashTargetX = MathUtils.clamp(GameManager.ARENA_WIDTH * 0.5f + MathUtils.cos(angle) * dist - boss.getWidth() * 0.5f, 340f, 820f);
            dashTargetY = MathUtils.clamp(GameManager.ARENA_HEIGHT * 0.52f + MathUtils.sin(angle) * (dist * 0.55f) - boss.getHeight() * 0.5f, 240f, 540f);
            if (anim != null) {
                anim.setFacingFromVector(dashTargetX - dashStartX, dashTargetY - dashStartY);
                anim.playState(AnimState.RUNNING);
            }
        } else if (choice == 1) {
            // Shooting Mega Beam
            action = Action.MEGA_BEAM_AIM;
            phaseTimer = MEGA_BEAM_AIM_TIME;
            beamAngleRad = MathUtils.atan2(dy, dx);
            beamDealtDamage = false;
            AudioManager.getInstance().playEnemy3ChargeSound();
            if (anim != null) {
                anim.setFacingFromVector(MathUtils.cos(beamAngleRad), MathUtils.sin(beamAngleRad));
                anim.playState(AnimState.SHOOTING);
            }
        } else if (choice == 2) {
            // Flying Roll -> Circular Enemy 2 bullet pattern
            action = Action.FLYING_ROLL;
            actionTriggered = false;
            if (anim != null) {
                anim.setFacingFromVector(dx, dy);
                anim.playState(AnimState.SPECIAL_ACTION);
            }
        } else {
            // Hulk Smash to ground -> tiny pattern ripple (<= 25% HP)
            action = Action.HULK_SMASH;
            actionTriggered = false;
            if (anim != null) {
                anim.setFacingFromVector(dx, dy);
                anim.playState(AnimState.ALT_SHOOTING);
            }
        }
    }

    private void fireCircularEnemy2Pattern(Enemy boss, BulletPool pool, float aw, float ah) {
        float cx = boss.getCenterX();
        float cy = boss.getCenterY();
        int count = 14;
        float step = MathUtils.PI2 / count;
        for (int i = 0; i < count; i++) {
            float angle = spiralOffset + i * step;
            pool.spawnBullet(cx, cy, 10f, angle, 220f, 1f,
                false, ENEMY2_BULLET_COLOR, BulletStyle.ENEMY_TYPE_2, aw, ah);
        }
        spiralOffset += step * 0.5f;
        AudioManager.getInstance().playEnemy2CircleSound();
    }

    private boolean isPlayerHitByBeam(Enemy boss, Player player) {
        float sx = boss.getCenterX();
        float sy = boss.getCenterY();
        float dirX = MathUtils.cos(beamAngleRad);
        float dirY = MathUtils.sin(beamAngleRad);
        float proj = (player.getCenterX() - sx) * dirX + (player.getCenterY() - sy) * dirY;
        if (proj < 0f || proj > MEGA_BEAM_LENGTH) {
            return false;
        }
        float cx = sx + dirX * proj;
        float cy = sy + dirY * proj;
        float distSq = (player.getCenterX() - cx) * (player.getCenterX() - cx)
            + (player.getCenterY() - cy) * (player.getCenterY() - cy);
        float r = MEGA_BEAM_HALF_WIDTH + player.getWidth() * 0.4f;
        return distSq <= r * r;
    }

    @Override
    public void renderBeam(Enemy boss, ShapeRenderer sr) {
        if (action != Action.MEGA_BEAM_AIM && action != Action.MEGA_BEAM_FIRE) {
            return;
        }
        float sx = boss.getCenterX();
        float sy = boss.getCenterY();
        float ex = sx + MathUtils.cos(beamAngleRad) * MEGA_BEAM_LENGTH;
        float ey = sy + MathUtils.sin(beamAngleRad) * MEGA_BEAM_LENGTH;

        if (action == Action.MEGA_BEAM_AIM) {
            float progress = 1f - MathUtils.clamp(phaseTimer / MEGA_BEAM_AIM_TIME, 0f, 1f);
            sr.setColor(1f, 0.25f, 0.65f, 0.45f + 0.50f * progress);
            sr.rectLine(sx, sy, ex, ey, 6f + progress * 6f);
        } else {
            sr.setColor(1f, 0.14f, 0.35f, 0.92f);
            sr.rectLine(sx, sy, ex, ey, MEGA_BEAM_HALF_WIDTH * 2f);
            sr.setColor(1f, 0.90f, 0.98f, 1f);
            sr.rectLine(sx, sy, ex, ey, MEGA_BEAM_HALF_WIDTH * 0.85f);
        }
    }

    @Override
    public int getPhaseNumber() {
        return 2;
    }
}
