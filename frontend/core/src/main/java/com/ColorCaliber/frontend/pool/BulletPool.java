package com.ColorCaliber.frontend.pool;

import com.ColorCaliber.frontend.entity.Bullet;
import com.ColorCaliber.frontend.entity.BulletStyle;
import com.badlogic.gdx.graphics.Color;

/**
 * Concrete Object Pool for {@link Bullet} instances.
 */
public class BulletPool extends ObjectPool<Bullet> {

    public BulletPool() {
        super(150, 1000);
    }

    @Override
    protected Bullet createObject() {
        return new Bullet();
    }

    /**
     * Convenience helper to spawn a bullet at a given angle in radians using default style.
     */
    public Bullet spawnBullet(float startX, float startY, float size,
                              float angleRad, float speed, float damage,
                              boolean fromPlayer, Color color,
                              float arenaWidth, float arenaHeight) {
        BulletStyle defaultStyle = fromPlayer ? BulletStyle.PLAYER_GUN : BulletStyle.ENEMY_BASIC;
        return spawnBullet(startX, startY, size, angleRad, speed, damage,
            fromPlayer, color, defaultStyle, arenaWidth, arenaHeight);
    }

    /**
     * Spawns a pooled bullet configured via {@link BulletFactory} with a specific {@link BulletStyle}.
     */
    public Bullet spawnBullet(float startX, float startY, float size,
                              float angleRad, float speed, float damage,
                              boolean fromPlayer, Color color, BulletStyle style,
                              float arenaWidth, float arenaHeight) {
        return BulletFactory.createBullet(
            this, startX, startY, size, angleRad, speed, damage,
            fromPlayer, color, style, arenaWidth, arenaHeight
        );
    }
}
