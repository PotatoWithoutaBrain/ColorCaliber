package com.ColorCaliber.frontend.weapon;

import com.ColorCaliber.frontend.entity.Bullet;
import com.ColorCaliber.frontend.entity.BulletStyle;
import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.pool.BulletPool;
import com.badlogic.gdx.graphics.Color;

/**
 * Upgrade Weapon Option 1 ("Shotgun"):
 * Fires 7 pellet bullets simultaneously in a wide frontal cone, each dealing
 * 150 damage (1,050 total burst potential) with a hard 0.75s cooldown.
 */
public class ShotgunWeapon extends Weapon {
    private static final Color BULLET_COLOR = new Color(1f, 0.65f, 0.1f, 1f);
    private static final int PELLET_COUNT = 7;
    private static final float PELLET_DAMAGE = 35f;
    private static final float HARD_COOLDOWN = 0.75f;
    private static final float SPREAD_STEP_RAD = (float) Math.toRadians(8.5); // ~51-degree wide frontal cone

    public ShotgunWeapon() {
        super("Shotgun", HARD_COOLDOWN, PELLET_DAMAGE, 520f);
    }

    @Override
    public void tryFire(float startX, float startY, float angleRad,
                        boolean isShootJustPressed, boolean isShootHeld,
                        BulletPool bulletPool, float arenaWidth, float arenaHeight) {
        if (isShootJustPressed && cooldownTimer <= 0f) {
            int half = PELLET_COUNT / 2;
            for (int i = -half; i <= half; i++) {
                float pelletAngle = angleRad + (i * SPREAD_STEP_RAD);
                Bullet pellet = bulletPool.spawnBullet(
                    startX, startY, 13f,
                    pelletAngle, bulletSpeed, baseDamage,
                    true, BULLET_COLOR, BulletStyle.PLAYER_SHOTGUN,
                    arenaWidth, arenaHeight
                );
                if (dotUpgraded) {
                    pellet.setAppliesDoT(true);
                }
            }
            cooldownTimer = fireDelay;
            AudioManager.getInstance().playShootSound();
        }
    }
}
