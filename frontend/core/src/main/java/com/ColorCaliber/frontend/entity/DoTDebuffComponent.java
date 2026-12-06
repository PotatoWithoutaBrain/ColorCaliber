package com.ColorCaliber.frontend.entity;

import com.ColorCaliber.frontend.manager.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

/**
 * Reusable Damage-Over-Time (DoT) debuff component attached to {@link Enemy} instances.
 * Deals 50 DPS continuously for 5.0 seconds (250 total damage) with pooled burning magenta
 * embers and floating numerical damage pop-ups.
 */
public class DoTDebuffComponent {

    public static final float DEFAULT_DPS = 10f;
    public static final float DEFAULT_DURATION = 5.0f;
    private static final float TICK_INTERVAL = 0.5f;
    private static final int EMBER_POOL_SIZE = 10;
    private static final int POPUP_POOL_SIZE = 6;

    private static class Ember {
        boolean active;
        float x;
        float y;
        float vx;
        float vy;
        float life;
        float maxLife;
        float size;
    }

    private static class DamagePopup {
        boolean active;
        float x;
        float y;
        float vy;
        float life;
        float maxLife;
        String text;
    }

    private final Ember[] embers = new Ember[EMBER_POOL_SIZE];
    private final DamagePopup[] popups = new DamagePopup[POPUP_POOL_SIZE];

    private boolean active;
    private float dps;
    private float remainingDuration;
    private float tickAccumulator;
    private float emberSpawnTimer;

    public DoTDebuffComponent() {
        for (int i = 0; i < EMBER_POOL_SIZE; i++) {
            embers[i] = new Ember();
        }
        for (int i = 0; i < POPUP_POOL_SIZE; i++) {
            popups[i] = new DamagePopup();
        }
        reset();
    }

    public void apply(float dps, float durationSeconds) {
        this.active = true;
        this.dps = Math.max(1f, dps);
        this.remainingDuration = Math.max(0.1f, durationSeconds);
    }

    public void reset() {
        this.active = false;
        this.dps = DEFAULT_DPS;
        this.remainingDuration = 0f;
        this.tickAccumulator = 0f;
        this.emberSpawnTimer = 0f;
        for (int i = 0; i < EMBER_POOL_SIZE; i++) {
            embers[i].active = false;
        }
        for (int i = 0; i < POPUP_POOL_SIZE; i++) {
            popups[i].active = false;
        }
    }

    public boolean isActive() {
        return active;
    }

    public void update(float delta, Enemy owner) {
        updateVisuals(delta);

        if (!active || owner == null || !owner.isActive() || owner.isDying()) {
            return;
        }

        float dt = Math.min(delta, remainingDuration);
        remainingDuration -= dt;
        tickAccumulator += dt;
        emberSpawnTimer -= delta;

        if (emberSpawnTimer <= 0f) {
            spawnEmber(owner.getCenterX(), owner.getCenterY(), owner.getWidth() * 0.45f);
            emberSpawnTimer = 0.09f;
        }

        while (tickAccumulator >= TICK_INTERVAL) {
            tickAccumulator -= TICK_INTERVAL;
            float tickDamage = dps * TICK_INTERVAL;
            owner.applyDoTDamage(tickDamage);
            spawnPopup(owner.getCenterX(), owner.getY() + owner.getHeight() + 10f, "-" + Math.round(tickDamage));
        }

        if (remainingDuration <= 0f) {
            if (tickAccumulator > 0.01f) {
                float finalDamage = dps * tickAccumulator;
                owner.applyDoTDamage(finalDamage);
                spawnPopup(owner.getCenterX(), owner.getY() + owner.getHeight() + 10f, "-" + Math.round(finalDamage));
            }
            tickAccumulator = 0f;
            active = false;
        }
    }

    private void spawnEmber(float cx, float cy, float spread) {
        for (int i = 0; i < EMBER_POOL_SIZE; i++) {
            Ember e = embers[i];
            if (!e.active) {
                e.active = true;
                e.x = cx + MathUtils.random(-spread, spread);
                e.y = cy + MathUtils.random(-spread * 0.6f, spread * 0.6f);
                e.vx = MathUtils.random(-18f, 18f);
                e.vy = MathUtils.random(32f, 68f);
                e.maxLife = MathUtils.random(0.35f, 0.65f);
                e.life = e.maxLife;
                e.size = MathUtils.random(3.5f, 6.5f);
                return;
            }
        }
    }

    private void spawnPopup(float x, float y, String text) {
        for (int i = 0; i < POPUP_POOL_SIZE; i++) {
            DamagePopup p = popups[i];
            if (!p.active) {
                p.active = true;
                p.x = x + MathUtils.random(-14f, 14f);
                p.y = y;
                p.vy = 36f;
                p.maxLife = 0.72f;
                p.life = p.maxLife;
                p.text = text;
                return;
            }
        }
    }

    private void updateVisuals(float delta) {
        for (int i = 0; i < EMBER_POOL_SIZE; i++) {
            Ember e = embers[i];
            if (!e.active) continue;
            e.x += e.vx * delta;
            e.y += e.vy * delta;
            e.life -= delta;
            if (e.life <= 0f) {
                e.active = false;
            }
        }
        for (int i = 0; i < POPUP_POOL_SIZE; i++) {
            DamagePopup p = popups[i];
            if (!p.active) continue;
            p.y += p.vy * delta;
            p.life -= delta;
            if (p.life <= 0f) {
                p.active = false;
            }
        }
    }

    public void renderEmbers(ShapeRenderer sr) {
        for (int i = 0; i < EMBER_POOL_SIZE; i++) {
            Ember e = embers[i];
            if (!e.active) continue;
            float alpha = MathUtils.clamp(e.life / e.maxLife, 0f, 1f);
            float sz = e.size * (0.5f + 0.5f * alpha);
            sr.setColor(1.0f, 0.14f, 0.78f, alpha * 0.92f);
            sr.rect(e.x - sz * 0.5f, e.y - sz * 0.5f, sz, sz);
            sr.setColor(1.0f, 0.78f, 0.96f, alpha);
            sr.rect(e.x - sz * 0.25f, e.y - sz * 0.25f, sz * 0.5f, sz * 0.5f);
        }
    }

    public void renderPopups(SpriteBatch batch) {
        BitmapFont font = AssetManager.getInstance().getHudSmallFont();
        if (font == null) {
            return;
        }
        for (int i = 0; i < POPUP_POOL_SIZE; i++) {
            DamagePopup p = popups[i];
            if (!p.active || p.text == null) continue;
            float alpha = MathUtils.clamp(p.life / p.maxLife, 0f, 1f);
            font.setColor(1.0f, 0.28f, 0.88f, alpha);
            font.draw(batch, p.text, p.x - 10f, p.y);
        }
        font.setColor(Color.WHITE);
    }
}
