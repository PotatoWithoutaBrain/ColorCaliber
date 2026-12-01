package com.ColorCaliber.frontend.entity;

import com.ColorCaliber.frontend.pool.BulletPool;
import com.ColorCaliber.frontend.pool.Poolable;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

/**
 * Pooled Enemy entity for ColorCaliber bullet-hell encounters.
 * Rendered as a colored rectangle with a health bar above it.
 */
public class Enemy extends Entity implements Poolable {

    public enum EnemyType {
        SHOOTER,
        SPINNER,
        DASHER,
        BOSS,
        ENEMY_TYPE_2,
        ENEMY_TYPE_3
    }

    private enum LaserPhase {
        IDLE,
        AIMING,
        FIRING
    }

    private static final Color ENEMY_BULLET_RED = new Color(0.95f, 0.2f, 0.25f, 1f);
    private static final Color ENEMY_BULLET_PURPLE = new Color(0.85f, 0.30f, 1.0f, 1f);
    private static final int CIRCLE_BULLET_COUNT = 12;
    private static final float LASER_AIM_DURATION = 1.0f;
    private static final float LASER_FIRE_DURATION = 0.35f;
    private static final float LASER_LENGTH = 1400f;
    private static final float LASER_HALF_WIDTH = 10f;
    private static final float LASER_DAMAGE = 25f;

    private EnemyType type;
    private float hp;
    private float maxHp;
    private float speed;
    private float shootTimer;
    private float shootInterval;
    private float spiralAngleRad;
    private float hitFlashTimer;
    private float strafeDir;
    private float strafeTimer;
    private boolean active;

    private LaserPhase laserPhase;
    private float laserTimer;
    private float laserAngleRad;
    private boolean laserDealtDamage;

    private float arenaWidth = 1200f;
    private float arenaHeight = 800f;

    public Enemy() {
        super(0, 0, 32f, 32f, new Color(0.92f, 0.18f, 0.22f, 1f));
        this.active = false;
    }

    public void init(EnemyType type, float spawnX, float spawnY, int roundNumber,
                     float arenaWidth, float arenaHeight) {
        this.type = type;
        this.arenaWidth = arenaWidth;
        this.arenaHeight = arenaHeight;
        this.spiralAngleRad = 0f;
        this.hitFlashTimer = 0f;
        this.active = true;

        this.width = 32f;
        this.height = 32f;
        this.maxHp = 200f;
        this.speed = 95f;
        this.shootInterval = 2.0f;
        this.strafeDir = MathUtils.randomBoolean() ? 1f : -1f;
        this.strafeTimer = MathUtils.random(1.5f, 3.0f);
        this.laserPhase = LaserPhase.IDLE;
        this.laserTimer = 0f;
        this.laserAngleRad = 0f;
        this.laserDealtDamage = false;

        if (type == EnemyType.ENEMY_TYPE_2) {
            this.shootInterval = 2.4f;
            this.color.set(0.78f, 0.22f, 0.92f, 1f);
        } else if (type == EnemyType.ENEMY_TYPE_3) {
            this.shootInterval = 3.2f;
            this.speed = 80f;
            this.color.set(0.98f, 0.52f, 0.12f, 1f);
        } else {
            this.color.set(0.92f, 0.18f, 0.22f, 1f); // Red Box
        }

        this.hp = this.maxHp;
        this.shootTimer = MathUtils.random(0.5f, shootInterval);
        this.x = MathUtils.clamp(spawnX, 0f, arenaWidth - width);
        this.y = MathUtils.clamp(spawnY, 0f, arenaHeight - height);
        updateBounds();
    }

    @Override
    public void update(float delta) {
    }

    public void updateAI(float delta, Player player, BulletPool bulletPool) {
        if (!active) return;

        if (hitFlashTimer > 0f) {
            hitFlashTimer -= delta;
        }

        strafeTimer -= delta;
        if (strafeTimer <= 0f) {
            strafeDir = -strafeDir;
            strafeTimer = MathUtils.random(1.5f, 3.0f);
        }

        float dx = player.getCenterX() - getCenterX();
        float dy = player.getCenterY() - getCenterY();
        float dist = (float) Math.sqrt(dx * dx + dy * dy);

        boolean isLaserLocked = (type == EnemyType.ENEMY_TYPE_3 && laserPhase == LaserPhase.FIRING);

        if (!isLaserLocked && dist > 0.001f) {
            float dirX = dx / dist;
            float dirY = dy / dist;
            float perpX = -dirY * strafeDir;
            float perpY = dirX * strafeDir;

            float moveX;
            float moveY;
            if (dist > 200f) {
                moveX = dirX * 0.85f + perpX * 0.35f;
                moveY = dirY * 0.85f + perpY * 0.35f;
            } else if (dist < 120f) {
                moveX = -dirX * 0.65f + perpX * 0.75f;
                moveY = -dirY * 0.65f + perpY * 0.75f;
            } else {
                moveX = perpX;
                moveY = perpY;
            }

            float moveLen = (float) Math.sqrt(moveX * moveX + moveY * moveY);
            if (moveLen > 0.001f) {
                x += (moveX / moveLen) * speed * delta;
                y += (moveY / moveLen) * speed * delta;
            }
        }

        x = MathUtils.clamp(x, 0f, arenaWidth - width);
        y = MathUtils.clamp(y, 0f, arenaHeight - height);
        updateBounds();

        if (type == EnemyType.ENEMY_TYPE_3) {
            updateLaserAttack(delta, player);
        } else {
            shootTimer -= delta;
            if (shootTimer <= 0f) {
                firePattern(player, bulletPool);
                shootTimer = shootInterval;
            }
        }
    }

    private void updateLaserAttack(float delta, Player player) {
        if (laserPhase == LaserPhase.IDLE) {
            shootTimer -= delta;
            if (shootTimer <= 0f) {
                laserAngleRad = MathUtils.atan2(player.getCenterY() - getCenterY(), player.getCenterX() - getCenterX());
                laserPhase = LaserPhase.AIMING;
                laserTimer = LASER_AIM_DURATION;
                laserDealtDamage = false;
            }
        } else if (laserPhase == LaserPhase.AIMING) {
            laserTimer -= delta;
            if (laserTimer <= 0f) {
                laserPhase = LaserPhase.FIRING;
                laserTimer = LASER_FIRE_DURATION;
                laserDealtDamage = false;
            }
        } else if (laserPhase == LaserPhase.FIRING) {
            if (!laserDealtDamage && !player.isDodgeRolling() && isPlayerHitByLaser(player)) {
                player.takeDamage(LASER_DAMAGE);
                laserDealtDamage = true;
            }
            laserTimer -= delta;
            if (laserTimer <= 0f) {
                laserPhase = LaserPhase.IDLE;
                shootTimer = shootInterval;
            }
        }
    }

    private boolean isPlayerHitByLaser(Player player) {
        float startX = getCenterX();
        float startY = getCenterY();
        float dirX = MathUtils.cos(laserAngleRad);
        float dirY = MathUtils.sin(laserAngleRad);

        float toPlayerX = player.getCenterX() - startX;
        float toPlayerY = player.getCenterY() - startY;
        float proj = toPlayerX * dirX + toPlayerY * dirY;
        if (proj < 0f || proj > LASER_LENGTH) {
            return false;
        }

        float closestX = startX + dirX * proj;
        float closestY = startY + dirY * proj;
        float diffX = player.getCenterX() - closestX;
        float diffY = player.getCenterY() - closestY;
        float hitRadius = LASER_HALF_WIDTH + player.getWidth() * 0.4f;
        return (diffX * diffX + diffY * diffY) <= (hitRadius * hitRadius);
    }

    private void firePattern(Player player, BulletPool bulletPool) {
        float cx = getCenterX();
        float cy = getCenterY();
        if (type == EnemyType.ENEMY_TYPE_2) {
            float angleStep = MathUtils.PI2 / CIRCLE_BULLET_COUNT;
            for (int i = 0; i < CIRCLE_BULLET_COUNT; i++) {
                float angle = spiralAngleRad + i * angleStep;
                bulletPool.spawnBullet(cx, cy, 9f, angle, 195f, 16f,
                    false, ENEMY_BULLET_PURPLE, arenaWidth, arenaHeight);
            }
            spiralAngleRad += angleStep * 0.5f;
        } else {
            float angleToPlayer = MathUtils.atan2(player.getCenterY() - cy, player.getCenterX() - cx);
            bulletPool.spawnBullet(cx, cy, 10f, angleToPlayer, 220f, 20f,
                false, ENEMY_BULLET_RED, arenaWidth, arenaHeight);
        }
    }

    public void takeDamage(float damage) {
        if (!active) return;
        hp -= damage;
        hitFlashTimer = 0.1f;
        if (hp <= 0f) {
            hp = 0f;
            active = false;
        }
    }

    @Override
    public void render(ShapeRenderer shapeRenderer) {
        if (!active) return;

        if (type == EnemyType.ENEMY_TYPE_3 && laserPhase != LaserPhase.IDLE) {
            float startX = getCenterX();
            float startY = getCenterY();
            float endX = startX + MathUtils.cos(laserAngleRad) * LASER_LENGTH;
            float endY = startY + MathUtils.sin(laserAngleRad) * LASER_LENGTH;

            if (laserPhase == LaserPhase.AIMING) {
                float progress = 1f - MathUtils.clamp(laserTimer / LASER_AIM_DURATION, 0f, 1f);
                float alpha = 0.35f + 0.55f * progress;
                shapeRenderer.setColor(1f, 0.85f - 0.55f * progress, 0.15f, alpha);
                shapeRenderer.rectLine(startX, startY, endX, endY, 3f + progress * 2f);
            } else if (laserPhase == LaserPhase.FIRING) {
                shapeRenderer.setColor(1f, 0.22f, 0.12f, 0.9f);
                shapeRenderer.rectLine(startX, startY, endX, endY, LASER_HALF_WIDTH * 2f);
                shapeRenderer.setColor(1f, 0.96f, 0.72f, 1f);
                shapeRenderer.rectLine(startX, startY, endX, endY, LASER_HALF_WIDTH * 0.8f);
            }
        }

        if (hitFlashTimer > 0f) {
            shapeRenderer.setColor(1f, 0.7f, 0.7f, 1f);
        } else {
            shapeRenderer.setColor(color);
        }
        shapeRenderer.rect(x, y, width, height);

        // Inner shade for crisp box look
        shapeRenderer.setColor(color.r * 0.7f, color.g * 0.6f, color.b * 0.65f, 1f);
        shapeRenderer.rect(x + 3f, y + 3f, width - 6f, height - 6f);

        // Health bar above enemy
        float barWidth = width + 8f;
        float barHeight = 5f;
        float barX = x - 4f;
        float barY = y + height + 6f;
        float hpRatio = maxHp > 0f ? MathUtils.clamp(hp / maxHp, 0f, 1f) : 0f;

        shapeRenderer.setColor(0.12f, 0.12f, 0.15f, 0.9f);
        shapeRenderer.rect(barX - 1f, barY - 1f, barWidth + 2f, barHeight + 2f);

        shapeRenderer.setColor(0.3f, 0.08f, 0.08f, 1f);
        shapeRenderer.rect(barX, barY, barWidth, barHeight);

        shapeRenderer.setColor(1f - hpRatio * 0.65f, 0.2f + hpRatio * 0.7f, 0.2f, 1f);
        shapeRenderer.rect(barX, barY, barWidth * hpRatio, barHeight);
    }

    @Override
    public void reset() {
        this.x = -200f;
        this.y = -200f;
        this.hp = 0f;
        this.maxHp = 1f;
        this.shootTimer = 0f;
        this.hitFlashTimer = 0f;
        this.laserPhase = LaserPhase.IDLE;
        this.laserTimer = 0f;
        this.laserDealtDamage = false;
        updateBounds();
    }

    @Override
    public boolean isActive() {
        return active;
    }

    @Override
    public void setActive(boolean active) {
        this.active = active;
    }

    public EnemyType getType() {
        return type;
    }
}
