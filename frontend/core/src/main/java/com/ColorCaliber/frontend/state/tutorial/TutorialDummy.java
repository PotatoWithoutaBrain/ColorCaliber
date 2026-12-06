package com.ColorCaliber.frontend.state.tutorial;

import com.ColorCaliber.frontend.entity.Entity;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

/**
 * Stationary Calibration Target Dummy spawned during tutorial shooting steps.
 */
public class TutorialDummy extends Entity {

    private final float maxHp;
    private float hp;
    private float hitFlashTimer;
    private float pulseTimer;
    private boolean active;

    public TutorialDummy(float centerX, float feetY, float maxHp) {
        super(centerX - 24f, feetY, 48f, 48f, new Color(0.12f, 0.92f, 1.0f, 1f));
        this.maxHp = Math.max(20f, maxHp);
        this.hp = this.maxHp;
        this.hitFlashTimer = 0f;
        this.pulseTimer = 0f;
        this.active = true;
        updateBounds();
    }

    @Override
    public void update(float delta) {
        pulseTimer += delta * 4f;
        if (hitFlashTimer > 0f) {
            hitFlashTimer = Math.max(0f, hitFlashTimer - delta);
        }
    }

    public boolean takeDamage(float damage) {
        if (!active || damage <= 0f) {
            return false;
        }
        hp -= damage;
        hitFlashTimer = 0.12f;
        if (hp <= 0f) {
            hp = 0f;
            active = false;
            return true;
        }
        return false;
    }

    @Override
    public void render(ShapeRenderer sr) {
        if (!active) {
            return;
        }
        float cx = getCenterX();
        float cy = getCenterY();

        // Ground shadow
        sr.setColor(0f, 0f, 0f, 0.42f);
        sr.ellipse(cx - 26f, y - 4f, 52f, 18f);

        // Outer neon target frame
        float pulse = 0.92f + 0.08f * MathUtils.sin(pulseTimer);
        if (hitFlashTimer > 0f) {
            sr.setColor(1f, 0.95f, 0.95f, 1f);
        } else {
            sr.setColor(0.95f * pulse, 0.18f, 0.72f, 1f);
        }
        sr.rect(x, y, width, height);

        if (hitFlashTimer > 0f) {
            sr.setColor(1f, 0.45f, 0.45f, 1f);
        } else {
            sr.setColor(0.10f, 0.86f, 1.0f, 1f);
        }
        sr.rect(x + 5f, y + 5f, width - 10f, height - 10f);

        // Bullseye core
        sr.setColor(0.05f, 0.04f, 0.12f, 1f);
        sr.rect(cx - 10f, cy - 10f, 20f, 20f);
        sr.setColor(1f, 0.88f, 0.28f, 1f);
        sr.rect(cx - 5f, cy - 5f, 10f, 10f);

        // Health bar above dummy
        float barW = 58f;
        float barH = 6f;
        float barX = cx - barW * 0.5f;
        float barY = y + height + 8f;
        float ratio = MathUtils.clamp(hp / maxHp, 0f, 1f);

        sr.setColor(0.08f, 0.08f, 0.14f, 0.92f);
        sr.rect(barX - 1f, barY - 1f, barW + 2f, barH + 2f);
        sr.setColor(0.28f, 0.08f, 0.14f, 1f);
        sr.rect(barX, barY, barW, barH);
        sr.setColor(0.14f, 0.96f, 1.0f, 1f);
        sr.rect(barX, barY, barW * ratio, barH);
    }

    public boolean isActive() {
        return active;
    }

    public float getHp() {
        return hp;
    }

    public float getMaxHp() {
        return maxHp;
    }
}
