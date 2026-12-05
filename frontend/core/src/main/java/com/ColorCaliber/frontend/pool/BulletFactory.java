package com.ColorCaliber.frontend.pool;

import com.ColorCaliber.frontend.entity.Bullet;
import com.ColorCaliber.frontend.entity.BulletStyle;
import com.ColorCaliber.frontend.manager.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * Factory pattern helper that configures pooled {@link Bullet} instances with
 * shared Flyweight {@link TextureRegion} sprites from {@link AssetManager}.
 */
public final class BulletFactory {

    private BulletFactory() {
    }

    public static Bullet createBullet(BulletPool pool, float startX, float startY, float size,
                                      float angleRad, float speed, float damage,
                                      boolean fromPlayer, Color fallbackColor, BulletStyle style,
                                      float arenaWidth, float arenaHeight) {
        Bullet bullet = pool.obtain();
        BulletStyle resolvedStyle = (style != null)
            ? style
            : (fromPlayer ? BulletStyle.PLAYER_GUN : BulletStyle.ENEMY_BASIC);

        float vx = (float) Math.cos(angleRad) * speed;
        float vy = (float) Math.sin(angleRad) * speed;
        TextureRegion region = AssetManager.getInstance().getBulletRegion(resolvedStyle);

        bullet.init(
            startX, startY, size, vx, vy, damage, fromPlayer,
            fallbackColor, resolvedStyle, region,
            arenaWidth, arenaHeight
        );
        return bullet;
    }
}
