package com.ColorCaliber.frontend.state.pacing;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

/**
 * Renders synthwave drop-in visual effects for an incoming enemy:
 * 1. Ground target reticle (telegraphs landing zone while enemy descends).
 * 2. Translucent neon cyan/magenta vertical light column/pillar.
 * 3. Expanding isometric diamond neon shockwave ring and flash on touchdown.
 */
public class EnemyDropEffect {

    private static final float BEAM_HEIGHT = 760f;
    private static final float TOUCHDOWN_RING_DURATION = 0.58f;
    private static final float BEAM_AFTERGLOW_DURATION = 0.30f;

    private final float centerX;
    private final float groundY;
    private final float baseRadius;
    private final float dropDuration;

    private float elapsed;
    private boolean landed;
    private float postLandTimer;

    public EnemyDropEffect(float centerX, float groundY, float enemyWidth, float dropDuration) {
        this.centerX = centerX;
        this.groundY = groundY;
        this.baseRadius = Math.max(26f, enemyWidth * 0.65f);
        this.dropDuration = Math.max(0.15f, dropDuration);
        this.elapsed = 0f;
        this.landed = false;
        this.postLandTimer = 0f;
    }

    public void onTouchdown() {
        if (!landed) {
            landed = true;
            postLandTimer = 0f;
        }
    }

    public void update(float delta) {
        elapsed += delta;
        if (landed) {
            postLandTimer += delta;
        } else if (elapsed >= dropDuration + 0.15f) {
            // Safety auto-land in case effect outlives its trigger
            onTouchdown();
        }
    }

    public boolean isLanded() {
        return landed;
    }

    public boolean isFinished() {
        return landed && postLandTimer >= TOUCHDOWN_RING_DURATION;
    }

    /**
     * Renders ground-level telegraph reticle and post-touchdown expanding isometric neon ring.
     * Should be called right after the floor grid and before entity sprites.
     */
    public void renderGroundEffect(ShapeRenderer sr) {
        if (!landed) {
            float progress = MathUtils.clamp(elapsed / dropDuration, 0f, 1f);
            float pulse = 0.72f + 0.28f * MathUtils.sin(elapsed * 18f);

            // Outer isometric targeting diamond shrinking in as enemy approaches
            float outerScale = MathUtils.lerp(1.45f, 0.85f, progress);
            float hw = baseRadius * outerScale;
            float hh = hw * 0.5f;

            // Translucent magenta floor glow
            sr.setColor(1.0f, 0.16f, 0.82f, (0.14f + 0.18f * progress) * pulse);
            sr.triangle(centerX, groundY + hh, centerX - hw, groundY, centerX + hw, groundY);
            sr.triangle(centerX, groundY - hh, centerX - hw, groundY, centerX + hw, groundY);

            // Crisp cyan isometric reticle border
            float lineW = 2.0f + progress * 1.6f;
            sr.setColor(0.08f, 0.96f, 1.0f, 0.85f * pulse);
            drawIsoDiamondOutline(sr, centerX, groundY, hw, hh, lineW);

            // Inner cross reticle
            float innerHw = baseRadius * 0.45f;
            float innerHh = innerHw * 0.5f;
            sr.setColor(1.0f, 0.35f, 0.90f, 0.85f);
            drawIsoDiamondOutline(sr, centerX, groundY, innerHw, innerHh, 1.5f);
            return;
        }

        // Touchdown expanding isometric shockwave ring + flash
        float t = MathUtils.clamp(postLandTimer / TOUCHDOWN_RING_DURATION, 0f, 1f);
        float easeOut = 1f - (1f - t) * (1f - t);
        float fade = 1f - t;

        // Initial impact flash on ground
        if (t < 0.35f) {
            float flashAlpha = (1f - t / 0.35f) * 0.65f;
            float fhW = baseRadius * (1.0f + t * 1.4f);
            float fhH = fhW * 0.5f;
            sr.setColor(0.82f, 0.98f, 1.0f, flashAlpha);
            sr.triangle(centerX, groundY + fhH, centerX - fhW, groundY, centerX + fhW, groundY);
            sr.triangle(centerX, groundY - fhH, centerX - fhW, groundY, centerX + fhW, groundY);
        }

        // Primary cyan expanding isometric ring
        float ringHw = baseRadius * (0.75f + easeOut * 2.35f);
        float ringHh = ringHw * 0.5f;
        sr.setColor(0.08f, 0.96f, 1.0f, fade * 0.95f);
        drawIsoDiamondOutline(sr, centerX, groundY, ringHw, ringHh, 3.6f * fade + 1.0f);

        // Secondary trailing magenta ring
        float trailHw = baseRadius * (0.50f + easeOut * 1.75f);
        float trailHh = trailHw * 0.5f;
        sr.setColor(1.0f, 0.18f, 0.85f, fade * 0.80f);
        drawIsoDiamondOutline(sr, centerX, groundY, trailHw, trailHh, 2.4f * fade + 0.8f);
    }

    /**
     * Renders the vertical synthwave neon light beam / pillar extending upward from the target tile.
     */
    public void renderBeamEffect(ShapeRenderer sr) {
        float beamAlpha;
        float widthScale;
        if (!landed) {
            float progress = MathUtils.clamp(elapsed / dropDuration, 0f, 1f);
            beamAlpha = 0.25f + 0.65f * progress;
            widthScale = MathUtils.lerp(1.25f, 0.72f, progress);
        } else {
            if (postLandTimer >= BEAM_AFTERGLOW_DURATION) {
                return;
            }
            float t = postLandTimer / BEAM_AFTERGLOW_DURATION;
            beamAlpha = (1f - t) * (1f - t);
            widthScale = MathUtils.lerp(1.45f, 0.12f, t);
        }

        float outerW = baseRadius * 0.95f * widthScale;
        float midW = baseRadius * 0.52f * widthScale;
        float coreW = baseRadius * 0.20f * widthScale;

        // Outer magenta neon haze column
        sr.setColor(1.0f, 0.14f, 0.82f, beamAlpha * 0.22f);
        sr.rect(centerX - outerW * 0.5f, groundY, outerW, BEAM_HEIGHT);

        // Mid cyan synthwave column
        sr.setColor(0.06f, 0.94f, 1.0f, beamAlpha * 0.42f);
        sr.rect(centerX - midW * 0.5f, groundY, midW, BEAM_HEIGHT);

        // Bright white-cyan laser core
        sr.setColor(0.88f, 0.99f, 1.0f, beamAlpha * 0.78f);
        sr.rect(centerX - coreW * 0.5f, groundY, coreW, BEAM_HEIGHT);
    }

    private static void drawIsoDiamondOutline(ShapeRenderer sr, float cx, float cy,
                                              float hw, float hh, float thickness) {
        sr.rectLine(cx, cy + hh, cx + hw, cy, thickness);
        sr.rectLine(cx + hw, cy, cx, cy - hh, thickness);
        sr.rectLine(cx, cy - hh, cx - hw, cy, thickness);
        sr.rectLine(cx - hw, cy, cx, cy + hh, thickness);
    }
}
