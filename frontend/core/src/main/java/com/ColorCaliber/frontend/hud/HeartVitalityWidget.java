package com.ColorCaliber.frontend.hud;

import com.ColorCaliber.frontend.manager.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;

/**
 * Renders 5 pixel-art heart slots representing up to 10 half-heart life units,
 * with a brief red/white flash and horizontal shake when damaged.
 */
public class HeartVitalityWidget extends HudWidget {

    private static final int HEART_SLOTS = 5;
    private static final int PIXEL_SCALE = 3;
    private static final float HEART_SIZE = AssetManager.HEART_W * PIXEL_SCALE; // 36px
    private static final float HEART_GAP = 6f;
    private static final float DAMAGE_FLASH_DURATION = 0.25f;
    private static final float HEAL_FLASH_DURATION = 0.35f;

    private int currentLives = 10;
    private int maxLives = 10;
    private float damageFlashTimer = 0f;
    private float healFlashTimer = 0f;

    public HeartVitalityWidget(float x, float y) {
        super(x, y, HEART_SLOTS * HEART_SIZE + (HEART_SLOTS - 1) * HEART_GAP, HEART_SIZE);
    }

    public void setLives(int currentLives, int maxLives) {
        int clampedMax = Math.max(2, maxLives);
        int clampedLives = MathUtils.clamp(currentLives, 0, clampedMax);
        if (clampedLives < this.currentLives) {
            this.damageFlashTimer = DAMAGE_FLASH_DURATION;
            this.healFlashTimer = 0f;
        } else if (clampedLives > this.currentLives) {
            this.healFlashTimer = HEAL_FLASH_DURATION;
        }
        this.currentLives = clampedLives;
        this.maxLives = clampedMax;
    }

    @Override
    public void update(float delta) {
        if (damageFlashTimer > 0f) {
            damageFlashTimer = Math.max(0f, damageFlashTimer - delta);
        }
        if (healFlashTimer > 0f) {
            healFlashTimer = Math.max(0f, healFlashTimer - delta);
        }
    }

    @Override
    public void render(SpriteBatch batch) {
        TextureRegion[] hearts = AssetManager.getInstance().getHeartRegions();
        if (hearts == null || hearts.length < 3) {
            return;
        }

        float shakeOffsetX = 0f;
        if (damageFlashTimer > 0f) {
            float progress = damageFlashTimer / DAMAGE_FLASH_DURATION;
            shakeOffsetX = MathUtils.sin(damageFlashTimer * 65f) * 4.5f * progress;
            float gb = 0.45f + 0.55f * (1f - progress);
            batch.setColor(1f, gb, gb, 1f);
        } else if (healFlashTimer > 0f) {
            float progress = healFlashTimer / HEAL_FLASH_DURATION;
            float r = 0.35f + 0.65f * (1f - progress);
            batch.setColor(r, 1f, 0.96f, 1f);
        } else {
            batch.setColor(Color.WHITE);
        }

        int slots = Math.max(1, (int) Math.ceil(maxLives / 2f));
        for (int i = 0; i < slots; i++) {
            int slotValue = MathUtils.clamp(currentLives - (i * 2), 0, 2);
            TextureRegion region = hearts[slotValue];
            float drawX = x + shakeOffsetX + i * (HEART_SIZE + HEART_GAP);
            batch.draw(region, drawX, y, HEART_SIZE, HEART_SIZE);
        }

        batch.setColor(Color.WHITE);
    }
}
