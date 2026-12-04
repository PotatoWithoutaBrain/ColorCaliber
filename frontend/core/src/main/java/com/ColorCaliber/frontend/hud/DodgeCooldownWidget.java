package com.ColorCaliber.frontend.hud;

import com.ColorCaliber.frontend.manager.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;

/**
 * Renders the 5-state slanted dodge cooldown bar with caliber color switching
 * and a brightness flash + 2px upward kick when reaching 100% ready.
 */
public class DodgeCooldownWidget extends HudWidget {

    private static final int PIXEL_SCALE = 3;
    private static final float BAR_WIDTH = AssetManager.BAR_FRAME_W * PIXEL_SCALE;   // 144px
    private static final float BAR_HEIGHT = AssetManager.BAR_FRAME_H * PIXEL_SCALE; // 33px
    private static final float READY_FLASH_DURATION = 0.18f;
    private static final float READY_KICK_PX = 2f;

    private float chargeRatio = 1.0f;
    private String caliberColorKey = AssetManager.CALIBER_CYAN;
    private float readyFlashTimer = 0f;

    public DodgeCooldownWidget(float x, float y) {
        super(x, y, BAR_WIDTH, BAR_HEIGHT);
    }

    public void setChargeRatio(float newChargeRatio) {
        float clamped = MathUtils.clamp(newChargeRatio, 0f, 1f);
        if (this.chargeRatio < 1f && clamped >= 1f) {
            this.readyFlashTimer = READY_FLASH_DURATION;
        }
        this.chargeRatio = clamped;
    }

    public void setCaliberColorKey(String caliberColorKey) {
        if (caliberColorKey != null && !caliberColorKey.isEmpty()) {
            this.caliberColorKey = caliberColorKey;
        }
    }

    @Override
    public void update(float delta) {
        if (readyFlashTimer > 0f) {
            readyFlashTimer = Math.max(0f, readyFlashTimer - delta);
        }
    }

    @Override
    public void render(SpriteBatch batch) {
        TextureRegion[] frames = AssetManager.getInstance().getDodgeBarRegions(caliberColorKey);
        if (frames == null || frames.length < 5) {
            return;
        }

        int frameIndex = MathUtils.clamp(MathUtils.floor(chargeRatio * 4f), 0, 4);
        TextureRegion frame = frames[frameIndex];

        float kickY = 0f;
        if (readyFlashTimer > 0f) {
            float flashProgress = readyFlashTimer / READY_FLASH_DURATION;
            kickY = READY_KICK_PX * flashProgress;
            batch.setColor(1f, 1f, 1f, 1f);
        } else if (chargeRatio < 1f) {
            batch.setColor(0.85f, 0.85f, 0.90f, 0.90f);
        } else {
            batch.setColor(Color.WHITE);
        }

        batch.draw(frame, x, y + kickY, BAR_WIDTH, BAR_HEIGHT);

        if (readyFlashTimer > 0f) {
            // Subtle additive brightness pulse over the bar on ready completion
            float flashAlpha = (readyFlashTimer / READY_FLASH_DURATION) * 0.45f;
            batch.setBlendFunction(com.badlogic.gdx.graphics.GL20.GL_SRC_ALPHA, com.badlogic.gdx.graphics.GL20.GL_ONE);
            batch.setColor(1f, 1f, 1f, flashAlpha);
            batch.draw(frame, x, y + kickY, BAR_WIDTH, BAR_HEIGHT);
            batch.setBlendFunction(com.badlogic.gdx.graphics.GL20.GL_SRC_ALPHA, com.badlogic.gdx.graphics.GL20.GL_ONE_MINUS_SRC_ALPHA);
        }

        batch.setColor(Color.WHITE);
    }
}
