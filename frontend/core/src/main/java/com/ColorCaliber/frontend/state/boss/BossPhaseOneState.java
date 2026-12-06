package com.ColorCaliber.frontend.state.boss;

import com.ColorCaliber.frontend.animation.EnemySpriteAnimation;
import com.ColorCaliber.frontend.animation.EnemySpriteAnimation.AnimState;
import com.ColorCaliber.frontend.entity.BulletStyle;
import com.ColorCaliber.frontend.entity.Enemy;
import com.ColorCaliber.frontend.entity.Player;
import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.manager.GameManager;
import com.ColorCaliber.frontend.pool.BulletPool;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

/**
 * Iron Man (Phase 1: 100% - 50% HP):
 * - Starting to fly animation on entrance taunt (Band 3)
 * - Flying (Band 0)
 * - Shooting: rapid 2-bullet Enemy 1 bullet pattern (Band 1)
 * - Other type shooting: laser bullet pattern (Band 2)
 */
public class BossPhaseOneState implements BossPhaseState {

    private enum Action {
        FLYING,
        RAPID_TWO_SHOT,
        LASER_AIM,
        LASER_FIRE
    }

    private static final Color ENEMY1_BULLET_COLOR = new Color(0.95f, 0.2f, 0.25f, 1f);
    private static final float ACTION_INTERVAL = 1.45f;
    private static final float LASER_AIM_TIME = 0.75f;
    private static final float LASER_FIRE_TIME = 0.35f;
    private static final float LASER_LENGTH = 1400f;
    private static final float LASER_HALF_WIDTH = 14f;

    private Action action = Action.FLYING;
    private float actionTimer = 1.0f;
    private float phaseTimer = 0f;
    private int rapidVolleysLeft = 0;
    private float rapidSubTimer = 0f;
    private float laserAngleRad = 0f;
    private boolean laserDealtDamage = false;
    private int attackToggle = 0;

    @Override
    public void enter(Enemy boss) {
        this.action = Action.FLYING;
        this.actionTimer = 1.0f;
        this.attackToggle = 0;
        EnemySpriteAnimation anim = boss.getSpriteAnimation();
        if (anim != null) {
            anim.playState(AnimState.RUNNING);
        }
    }

    @Override
    public void update(Enemy boss, float delta, Player player, BulletPool bulletPool,
                       float arenaWidth, float arenaHeight, GameManager gameManager) {
        EnemySpriteAnimation anim = boss.getSpriteAnimation();
        float dx = player.getCenterX() - boss.getCenterX();
        float dy = player.getCenterY() - boss.getCenterY();

        if (action == Action.FLYING) {
            if (anim != null) {
                if (anim.getState() != AnimState.RUNNING) {
                    anim.playState(AnimState.RUNNING);
                }
                anim.update(delta);
            }
            actionTimer -= delta;
            if (actionTimer <= 0f) {
                if (attackToggle % 2 == 0) {
                    action = Action.RAPID_TWO_SHOT;
                    rapidVolleysLeft = 3;
                    rapidSubTimer = 0f;
                    if (anim != null) {
                        anim.setFacingFromVector(dx, dy);
                        anim.playState(AnimState.SHOOTING);
                    }
                } else {
                    action = Action.LASER_AIM;
                    phaseTimer = LASER_AIM_TIME;
                    laserAngleRad = MathUtils.atan2(dy, dx);
                    laserDealtDamage = false;
                    AudioManager.getInstance().playEnemy3ChargeSound();
                    if (anim != null) {
                        anim.setFacingFromVector(MathUtils.cos(laserAngleRad), MathUtils.sin(laserAngleRad));
                        anim.playState(AnimState.ALT_SHOOTING);
                    }
                }
                attackToggle++;
            }
        } else if (action == Action.RAPID_TWO_SHOT) {
            if (anim != null) {
                anim.setFacingFromVector(dx, dy);
                anim.update(delta);
            }
            rapidSubTimer -= delta;
            if (rapidSubTimer <= 0f && rapidVolleysLeft > 0) {
                fireRapidTwoEnemy1Bullets(boss, player, bulletPool, arenaWidth, arenaHeight);
                rapidVolleysLeft--;
                rapidSubTimer = 0.16f;
            }
            if (rapidVolleysLeft <= 0 && (anim == null || anim.isCurrentAnimationFinished())) {
                action = Action.FLYING;
                actionTimer = ACTION_INTERVAL;
                if (anim != null) {
                    anim.playState(AnimState.RUNNING);
                }
            }
        } else if (action == Action.LASER_AIM) {
            if (anim != null) {
                anim.setFacingFromVector(MathUtils.cos(laserAngleRad), MathUtils.sin(laserAngleRad));
                anim.update(delta * 0.6f);
            }
            phaseTimer -= delta;
            if (phaseTimer <= 0f) {
                action = Action.LASER_FIRE;
                phaseTimer = LASER_FIRE_TIME;
                laserDealtDamage = false;
                AudioManager.getInstance().playEnemy3LaserSound();
                // Also emit a fast laser-bullet stream along the laser line
                for (int i = -1; i <= 1; i++) {
                    bulletPool.spawnBullet(
                        boss.getCenterX(), boss.getCenterY(), 11f,
                        laserAngleRad + i * 0.06f, 340f, 1f,
                        false, ENEMY1_BULLET_COLOR, BulletStyle.ENEMY_BOSS, arenaWidth, arenaHeight
                    );
                }
            }
        } else if (action == Action.LASER_FIRE) {
            if (anim != null) {
                anim.update(delta * 1.4f);
            }
            if (!laserDealtDamage && !player.isDodgeRolling() && isPlayerHitByLaser(boss, player)) {
                player.takeDamage(3f); // 1.5 hearts (3 half-heart units)
                laserDealtDamage = true;
            }
            phaseTimer -= delta;
            if (phaseTimer <= 0f) {
                action = Action.FLYING;
                actionTimer = ACTION_INTERVAL;
                if (anim != null) {
                    anim.playState(AnimState.RUNNING);
                }
            }
        }
    }

    private void fireRapidTwoEnemy1Bullets(Enemy boss, Player player, BulletPool pool, float aw, float ah) {
        float cx = boss.getCenterX();
        float cy = boss.getCenterY();
        float angle = MathUtils.atan2(player.getCenterY() - cy, player.getCenterX() - cx);
        float perpX = -MathUtils.sin(angle) * 10f;
        float perpY = MathUtils.cos(angle) * 10f;

        pool.spawnBullet(cx - perpX, cy - perpY, 10f, angle, 260f, 1f,
            false, ENEMY1_BULLET_COLOR, BulletStyle.ENEMY_BASIC, aw, ah);
        pool.spawnBullet(cx + perpX, cy + perpY, 10f, angle, 260f, 1f,
            false, ENEMY1_BULLET_COLOR, BulletStyle.ENEMY_BASIC, aw, ah);
        AudioManager.getInstance().playEnemy1ShootSound();
    }

    private boolean isPlayerHitByLaser(Enemy boss, Player player) {
        float sx = boss.getCenterX();
        float sy = boss.getCenterY();
        float dirX = MathUtils.cos(laserAngleRad);
        float dirY = MathUtils.sin(laserAngleRad);
        float proj = (player.getCenterX() - sx) * dirX + (player.getCenterY() - sy) * dirY;
        if (proj < 0f || proj > LASER_LENGTH) {
            return false;
        }
        float cx = sx + dirX * proj;
        float cy = sy + dirY * proj;
        float distSq = (player.getCenterX() - cx) * (player.getCenterX() - cx)
            + (player.getCenterY() - cy) * (player.getCenterY() - cy);
        float r = LASER_HALF_WIDTH + player.getWidth() * 0.4f;
        return distSq <= r * r;
    }

    @Override
    public void renderBeam(Enemy boss, ShapeRenderer sr) {
        if (action != Action.LASER_AIM && action != Action.LASER_FIRE) {
            return;
        }
        float sx = boss.getCenterX();
        float sy = boss.getCenterY();
        float ex = sx + MathUtils.cos(laserAngleRad) * LASER_LENGTH;
        float ey = sy + MathUtils.sin(laserAngleRad) * LASER_LENGTH;

        if (action == Action.LASER_AIM) {
            float progress = 1f - MathUtils.clamp(phaseTimer / LASER_AIM_TIME, 0f, 1f);
            sr.setColor(1f, 0.78f - 0.45f * progress, 0.16f, 0.4f + 0.5f * progress);
            sr.rectLine(sx, sy, ex, ey, 3f + progress * 2.5f);
        } else {
            sr.setColor(1f, 0.18f, 0.22f, 0.9f);
            sr.rectLine(sx, sy, ex, ey, LASER_HALF_WIDTH * 2f);
            sr.setColor(1f, 0.94f, 0.72f, 1f);
            sr.rectLine(sx, sy, ex, ey, LASER_HALF_WIDTH * 0.75f);
        }
    }

    @Override
    public int getPhaseNumber() {
        return 1;
    }
}
