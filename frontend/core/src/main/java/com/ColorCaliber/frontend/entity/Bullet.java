package com.ColorCaliber.frontend.entity;

import com.ColorCaliber.frontend.pool.Poolable;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

/**
 * Pooled bullet entity used for both player weapons and enemy bullet-hell patterns.
 * Renders shared Flyweight pixel-art sprites via {@link SpriteBatch} with automatic
 * fallback to {@link ShapeRenderer} if sprites are unavailable.
 */
public class Bullet extends Entity implements Poolable {
    private float vx;
    private float vy;
    private float damage;
    private boolean fromPlayer;
    private boolean active;

    private BulletStyle style;
    private TextureRegion spriteRegion;
    private float rotationDeg;
    private float renderScale;
    private boolean appliesDoT;

    private float arenaWidth = 1200f;
    private float arenaHeight = 720f;

    public Bullet() {
        super(0, 0, 10, 10, Color.YELLOW);
        this.active = false;
        this.style = BulletStyle.PLAYER_GUN;
        this.spriteRegion = null;
        this.rotationDeg = 0f;
        this.renderScale = 1f;
    }

    public void init(float centerX, float centerY, float size, float vx, float vy,
                     float damage, boolean fromPlayer, Color bulletColor,
                     float arenaWidth, float arenaHeight) {
        init(centerX, centerY, size, vx, vy, damage, fromPlayer, bulletColor,
            fromPlayer ? BulletStyle.PLAYER_GUN : BulletStyle.ENEMY_BASIC, null,
            arenaWidth, arenaHeight);
    }

    public void init(float centerX, float centerY, float size, float vx, float vy,
                     float damage, boolean fromPlayer, Color bulletColor,
                     BulletStyle style, TextureRegion spriteRegion,
                     float arenaWidth, float arenaHeight) {
        this.width = size;
        this.height = size;
        this.x = centerX - size * 0.5f;
        this.y = centerY - size * 0.5f;
        this.vx = vx;
        this.vy = vy;
        this.damage = damage;
        this.fromPlayer = fromPlayer;
        this.color.set(bulletColor != null ? bulletColor : Color.WHITE);
        this.style = (style != null) ? style : (fromPlayer ? BulletStyle.PLAYER_GUN : BulletStyle.ENEMY_BASIC);
        this.spriteRegion = spriteRegion;
        this.renderScale = this.style.getRenderScale();
        this.appliesDoT = false;
        this.rotationDeg = MathUtils.atan2(vy, vx) * MathUtils.radiansToDegrees;
        this.arenaWidth = arenaWidth;
        this.arenaHeight = arenaHeight;
        this.active = true;
        updateBounds();
    }

    @Override
    public void update(float delta) {
        if (!active) return;

        x += vx * delta;
        y += vy * delta;
        if (style != null && !style.usesDirectionalRotation() && style.getSpinDegreesPerSec() != 0f) {
            rotationDeg = (rotationDeg + style.getSpinDegreesPerSec() * delta) % 360f;
        }
        updateBounds();

        // Deactivate if outside arena boundaries
        if (x + width < 0 || x > arenaWidth || y + height < 0 || y > arenaHeight) {
            active = false;
        }
    }

    public boolean usesSprite() {
        return spriteRegion != null;
    }

    public void render(SpriteBatch batch) {
        if (!active || spriteRegion == null) return;

        float drawSize = Math.max(16f, width * 1.95f * renderScale);
        float drawX = getCenterX() - drawSize * 0.5f;
        float drawY = getCenterY() - drawSize * 0.5f;

        batch.setColor(Color.WHITE);
        batch.draw(
            spriteRegion,
            drawX, drawY,
            drawSize * 0.5f, drawSize * 0.5f,
            drawSize, drawSize,
            1f, 1f,
            rotationDeg
        );
    }

    @Override
    public void render(ShapeRenderer shapeRenderer) {
        if (!active || spriteRegion != null) return;
        // Fallback vector rendering if sprite sheet is unavailable
        shapeRenderer.setColor(color);
        shapeRenderer.rect(x, y, width, height);

        shapeRenderer.setColor(1f, 1f, 1f, 0.85f);
        float margin = Math.max(1.5f, width * 0.25f);
        shapeRenderer.rect(x + margin, y + margin, width - margin * 2, height - margin * 2);
    }

    @Override
    public void reset() {
        this.x = -100f;
        this.y = -100f;
        this.vx = 0f;
        this.vy = 0f;
        this.damage = 0f;
        this.fromPlayer = false;
        this.style = BulletStyle.PLAYER_GUN;
        this.spriteRegion = null;
        this.rotationDeg = 0f;
        this.renderScale = 1f;
        this.appliesDoT = false;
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

    public float getDamage() {
        return damage;
    }

    public boolean isFromPlayer() {
        return fromPlayer;
    }

    public BulletStyle getStyle() {
        return style;
    }

    public boolean appliesDoT() {
        return appliesDoT;
    }

    public void setAppliesDoT(boolean appliesDoT) {
        this.appliesDoT = appliesDoT;
    }
}
