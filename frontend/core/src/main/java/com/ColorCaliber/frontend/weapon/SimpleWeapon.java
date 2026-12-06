package com.ColorCaliber.frontend.weapon;

import com.ColorCaliber.frontend.entity.BulletStyle;
import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.pool.BulletPool;
import com.badlogic.gdx.graphics.Color;

/**
 * Initial weapon ("Straight Blaster"):
 * Semi-automatic neon blaster with a strict 0.2s anti-spam cooldown between shots.
 */
public class SimpleWeapon extends Weapon {
    public static final float ANTI_SPAM_COOLDOWN = 0.2f;
    private static final Color BULLET_COLOR = new Color(0.10f, 0.94f, 1.0f, 1f);

    public SimpleWeapon() {
        super("Straight Blaster", ANTI_SPAM_COOLDOWN, 20f, 580f);
    }

    @Override
    public void tryFire(float startX, float startY, float angleRad,
                        boolean isShootJustPressed, boolean isShootHeld,
                        BulletPool bulletPool, float arenaWidth, float arenaHeight) {
        if (isShootJustPressed && cooldownTimer <= 0f) {
            bulletPool.spawnBullet(
                startX, startY, 12f,
                angleRad, bulletSpeed, baseDamage,
                true, BULLET_COLOR, BulletStyle.PLAYER_GUN,
                arenaWidth, arenaHeight
            );
            cooldownTimer = fireDelay;
            AudioManager.getInstance().playShootSound();
        }
    }
}
