package com.ColorCaliber.frontend.weapon;

import com.ColorCaliber.frontend.entity.Bullet;
import com.ColorCaliber.frontend.entity.BulletStyle;
import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.pool.BulletPool;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;

/**
 * Upgrade Weapon Option 2 ("SMG"):
 * Fires 2 bullets simultaneously side-by-side in a tight forward dual-stream,
 * with each bullet dealing 90 damage (180 total per fire frame).
 */
public class SmgWeapon extends Weapon {
    private static final Color BULLET_COLOR = new Color(0.32f, 1f, 0.36f, 1f);
    private static final float DUAL_STREAM_OFFSET = 6.5f;
    private static final float MAX_JITTER_RAD = (float) Math.toRadians(2.2);

    public SmgWeapon() {
        super("Rapid SMG", 0.09f, 15f, 640f);
    }

    @Override
    public void tryFire(float startX, float startY, float angleRad,
                        boolean isShootJustPressed, boolean isShootHeld,
                        BulletPool bulletPool, float arenaWidth, float arenaHeight) {
        if (isShootHeld && cooldownTimer <= 0f) {
            float jitter = MathUtils.random(-MAX_JITTER_RAD, MAX_JITTER_RAD);
            float fireAngle = angleRad + jitter;
            float perpX = -MathUtils.sin(fireAngle) * DUAL_STREAM_OFFSET;
            float perpY = MathUtils.cos(fireAngle) * DUAL_STREAM_OFFSET;

            Bullet left = bulletPool.spawnBullet(
                startX - perpX, startY - perpY, 9f,
                fireAngle, bulletSpeed, baseDamage,
                true, BULLET_COLOR, BulletStyle.PLAYER_SMG,
                arenaWidth, arenaHeight
            );
            Bullet right = bulletPool.spawnBullet(
                startX + perpX, startY + perpY, 9f,
                fireAngle, bulletSpeed, baseDamage,
                true, BULLET_COLOR, BulletStyle.PLAYER_SMG,
                arenaWidth, arenaHeight
            );
            if (dotUpgraded) {
                left.setAppliesDoT(true);
                right.setAppliesDoT(true);
            }
            cooldownTimer = fireDelay;
            AudioManager.getInstance().playShootSound();
        }
    }
}
