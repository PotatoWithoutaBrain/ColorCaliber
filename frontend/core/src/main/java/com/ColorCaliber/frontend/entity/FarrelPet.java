package com.ColorCaliber.frontend.entity;

import com.ColorCaliber.frontend.animation.DirectionalAnimation;
import com.ColorCaliber.frontend.pool.BulletPool;
import com.ColorCaliber.frontend.pool.EnemyPool;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;

import java.util.List;

/**
 * Companion pet ("Farrel Yanuar") unlocked in the Item Shop after Stage 4 (Round 5+)
 * for 10 gems. Hovers beside the player, faces the nearest active enemy across 8 angles
 * using {@code farelsheet.png}, and fires 1 unique {@link BulletStyle#PET_FARREL} bolt.
 */
public class FarrelPet implements Disposable {

    private static final float RENDER_SIZE = 44f;
    private static final float FOLLOW_OFFSET_X = -40f;
    private static final float FOLLOW_OFFSET_Y = 34f;
    private static final float FOLLOW_LERP_RATE = 7.5f;
    private static final float HOVER_AMPLITUDE = 5f;
    private static final float HOVER_SPEED = 4.5f;

    private static final float FIRE_COOLDOWN = 0.80f;
    private static final float BULLET_SPEED = 640f;
    private static final float BULLET_SIZE = 12f;
    private static final float BULLET_DAMAGE = 14f;
    private static final Color PET_BULLET_COLOR = new Color(0.75f, 0.50f, 1.0f, 1f);

    private DirectionalAnimation animation;
    private boolean active;
    private float centerX;
    private float centerY;
    private float hoverTime;
    private float fireCooldown;

    public FarrelPet() {
        if (Gdx.files != null && Gdx.files.internal("farelsheet.png").exists()) {
            try {
                this.animation = DirectionalAnimation.createFarrel();
            } catch (Exception e) {
                if (Gdx.app != null) {
                    Gdx.app.error("FarrelPet", "Could not load farelsheet.png: " + e.getMessage());
                }
                this.animation = null;
            }
        }
        this.active = false;
    }

    public void activate(float playerCenterX, float playerCenterY) {
        this.active = true;
        this.centerX = playerCenterX + FOLLOW_OFFSET_X;
        this.centerY = playerCenterY + FOLLOW_OFFSET_Y;
        this.hoverTime = 0f;
        this.fireCooldown = 0.25f;
        if (animation != null) {
            animation.resetState();
        }
    }

    public void deactivate() {
        this.active = false;
        this.hoverTime = 0f;
        this.fireCooldown = 0f;
        if (animation != null) {
            animation.resetState();
        }
    }

    public boolean isActive() {
        return active;
    }

    public float getY() {
        return centerY;
    }

    public void update(float delta, Player player, EnemyPool enemyPool, BulletPool bulletPool,
                       boolean canFire, float arenaWidth, float arenaHeight) {
        if (!active || player == null) {
            return;
        }

        hoverTime += delta;
        float bobY = MathUtils.sin(hoverTime * HOVER_SPEED) * HOVER_AMPLITUDE;
        float targetPosX = player.getCenterX() + FOLLOW_OFFSET_X;
        float targetPosY = player.getCenterY() + FOLLOW_OFFSET_Y + bobY;

        float blend = 1f - (float) Math.exp(-FOLLOW_LERP_RATE * delta);
        centerX = MathUtils.lerp(centerX, targetPosX, blend);
        centerY = MathUtils.lerp(centerY, targetPosY, blend);
        centerX = MathUtils.clamp(centerX, 20f, arenaWidth - 20f);
        centerY = MathUtils.clamp(centerY, 20f, arenaHeight - 20f);

        Enemy nearestEnemy = findNearestTarget(enemyPool);
        float aimDx = player.getTargetX() - centerX;
        float aimDy = player.getTargetY() - centerY;
        if (nearestEnemy != null) {
            aimDx = nearestEnemy.getCenterX() - centerX;
            aimDy = nearestEnemy.getCenterY() - centerY;
        }

        if (animation != null) {
            animation.update(delta, 0f, 0f, aimDx, aimDy);
        }

        if (fireCooldown > 0f) {
            fireCooldown -= delta;
        }

        if (canFire && nearestEnemy != null && fireCooldown <= 0f) {
            fireCooldown = FIRE_COOLDOWN;
            float angleRad = MathUtils.atan2(aimDy, aimDx);
            float muzzleX = centerX + MathUtils.cos(angleRad) * 16f;
            float muzzleY = centerY + MathUtils.sin(angleRad) * 16f;
            bulletPool.spawnBullet(
                muzzleX, muzzleY, BULLET_SIZE,
                angleRad, BULLET_SPEED, BULLET_DAMAGE,
                true, PET_BULLET_COLOR, BulletStyle.PET_FARREL,
                arenaWidth, arenaHeight
            );
            if (animation != null) {
                animation.triggerShoot();
            }
        }
    }

    private Enemy findNearestTarget(EnemyPool enemyPool) {
        if (enemyPool == null) {
            return null;
        }
        List<Enemy> enemies = enemyPool.getActiveObjects();
        Enemy best = null;
        float bestDistSq = Float.MAX_VALUE;
        for (int i = 0; i < enemies.size(); i++) {
            Enemy e = enemies.get(i);
            if (!e.isActive() || e.isDying() || e.isInvulnerable()) {
                continue;
            }
            float dx = e.getCenterX() - centerX;
            float dy = e.getCenterY() - centerY;
            float d2 = dx * dx + dy * dy;
            if (d2 < bestDistSq) {
                bestDistSq = d2;
                best = e;
            }
        }
        return best;
    }

    public void render(ShapeRenderer sr) {
        if (!active) {
            return;
        }
        float bob = MathUtils.sin(hoverTime * HOVER_SPEED) * HOVER_AMPLITUDE;
        float shadowY = centerY - 22f - bob * 0.5f;
        sr.setColor(0f, 0f, 0f, 0.34f);
        sr.ellipse(centerX - 14f, shadowY - 5f, 28f, 10f);

        sr.setColor(0.68f, 0.44f, 1.0f, 0.38f);
        sr.ellipse(centerX - 18f, centerY - 18f, 36f, 24f);
    }

    public void render(SpriteBatch batch) {
        if (!active || animation == null) {
            return;
        }
        batch.setColor(Color.WHITE);
        animation.draw(batch, centerX - RENDER_SIZE * 0.5f, centerY - RENDER_SIZE * 0.5f, RENDER_SIZE, RENDER_SIZE);
    }

    @Override
    public void dispose() {
        if (animation != null) {
            animation.dispose();
            animation = null;
        }
    }
}
