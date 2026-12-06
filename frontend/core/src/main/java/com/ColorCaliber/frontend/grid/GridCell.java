package com.ColorCaliber.frontend.grid;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;

/**
 * Represents a single isometric diamond tile within the Colour Grid arena.
 */
public class GridCell {
    private final int col;
    private final int row;
    private final float isoX;
    private final float isoY;
    private final float tileWidth;
    private final float tileHeight;
    private final Rectangle bounds;

    private GridType baseType;
    private GridType currentType;
    private float pulseTimer;

    private boolean revealed;
    private float revealAnimProgress;
    private float synthwaveFlashTimer;
    private float synthwaveFlashDuration;

    private static final float REVEAL_ANIM_DURATION = 0.28f;
    private static final float DEFAULT_REVEAL_FLASH_DURATION = 0.36f;

    public GridCell(int col, int row, float isoX, float isoY, float tileWidth, float tileHeight) {
        this.col = col;
        this.row = row;
        this.isoX = isoX;
        this.isoY = isoY;
        this.tileWidth = tileWidth;
        this.tileHeight = tileHeight;
        this.bounds = new Rectangle(isoX - tileWidth * 0.5f, isoY - tileHeight * 0.5f, tileWidth, tileHeight);
        this.baseType = GridType.NORMAL;
        this.currentType = GridType.NORMAL;
        this.pulseTimer = 0f;
        this.revealed = true;
        this.revealAnimProgress = 1f;
        this.synthwaveFlashTimer = 0f;
        this.synthwaveFlashDuration = DEFAULT_REVEAL_FLASH_DURATION;
    }

    public GridCell(int col, int row, float x, float y, float size) {
        this(col, row, x, y, size, size * 0.5f);
    }

    public void setPatternType(GridType type) {
        this.baseType = type;
        this.currentType = type;
    }

    public void setCurrentType(GridType type) {
        this.currentType = type;
    }

    public void revertToBaseType() {
        this.currentType = this.baseType;
    }

    public void hideForIntro() {
        this.revealed = false;
        this.revealAnimProgress = 0f;
        this.synthwaveFlashTimer = 0f;
    }

    public void triggerReveal() {
        this.revealed = true;
        this.revealAnimProgress = 0f;
        this.synthwaveFlashDuration = DEFAULT_REVEAL_FLASH_DURATION;
        this.synthwaveFlashTimer = DEFAULT_REVEAL_FLASH_DURATION;
    }

    public void revealImmediately() {
        this.revealed = true;
        this.revealAnimProgress = 1f;
        this.synthwaveFlashTimer = 0f;
    }

    public void triggerSynthwavePulse(float duration) {
        if (duration <= 0f) {
            return;
        }
        this.synthwaveFlashDuration = Math.max(duration, 0.05f);
        this.synthwaveFlashTimer = Math.max(this.synthwaveFlashTimer, duration);
    }

    public boolean isRevealed() {
        return revealed;
    }

    public void update(float delta) {
        pulseTimer += delta * 4f;
        if (revealed && revealAnimProgress < 1f) {
            revealAnimProgress = Math.min(1f, revealAnimProgress + delta / REVEAL_ANIM_DURATION);
        }
        if (synthwaveFlashTimer > 0f) {
            synthwaveFlashTimer = Math.max(0f, synthwaveFlashTimer - delta);
        }
    }

    /**
     * Renders the tile face as a 2:1 isometric diamond (rhombus).
     */
    public void render(ShapeRenderer shapeRenderer) {
        float baseHw = tileWidth * 0.5f - 1.2f;
        float baseHh = tileHeight * 0.5f - 0.7f;

        if (!revealed) {
            // Dormant dark synthwave socket awaiting BPM-synced reveal
            boolean alt = (col + row) % 2 == 0;
            if (alt) {
                shapeRenderer.setColor(0.085f, 0.095f, 0.145f, 1f);
            } else {
                shapeRenderer.setColor(0.072f, 0.080f, 0.125f, 1f);
            }
            shapeRenderer.triangle(isoX, isoY + baseHh, isoX - baseHw, isoY, isoX + baseHw, isoY);
            shapeRenderer.triangle(isoX, isoY - baseHh, isoX - baseHw, isoY, isoX + baseHw, isoY);
            renderSynthwaveRevealOverlay(shapeRenderer, baseHw, baseHh);
            return;
        }

        // Smooth pop-in scale with subtle synthwave overshoot during reveal
        float scale = 1f;
        if (revealAnimProgress < 1f) {
            float t = revealAnimProgress;
            float inv = 1f - t;
            // Ease-out back curve: starts at 0.28, overshoots briefly to ~1.05, settles at 1.0
            float eased = 1f - inv * inv * inv + 0.16f * (float) Math.sin(t * Math.PI);
            scale = 0.28f + 0.72f * Math.min(1.06f, eased);
        }

        float hw = baseHw * scale;
        float hh = baseHh * scale;
        Color baseColor = currentType.getColor();

        // 1. Normal Floor: Subtle isometric checkerboard alternation
        if (currentType == GridType.NORMAL) {
            boolean alt = (col + row) % 2 == 0;
            if (alt) {
                shapeRenderer.setColor(0.18f, 0.21f, 0.28f, 1f);
            } else {
                shapeRenderer.setColor(0.14f, 0.16f, 0.22f, 1f);
            }
            shapeRenderer.triangle(isoX, isoY + hh, isoX - hw, isoY, isoX + hw, isoY);
            shapeRenderer.triangle(isoX, isoY - hh, isoX - hw, isoY, isoX + hw, isoY);
            renderSynthwaveRevealOverlay(shapeRenderer, hw, hh);
            return;
        }

        // 2. Red Hazard Zone
        if (currentType == GridType.RED) {
            float pulse = 0.85f + 0.15f * (float) Math.sin(pulseTimer * 1.5f);
            shapeRenderer.setColor(baseColor.r * pulse, baseColor.g * 0.6f, baseColor.b * 0.6f, 1f);
            shapeRenderer.triangle(isoX, isoY + hh, isoX - hw, isoY, isoX + hw, isoY);
            shapeRenderer.triangle(isoX, isoY - hh, isoX - hw, isoY, isoX + hw, isoY);

            // Inner hazard diamond
            float inHw = hw * 0.42f;
            float inHh = hh * 0.42f;
            shapeRenderer.setColor(1f, 0.35f, 0.40f, 1f);
            shapeRenderer.triangle(isoX, isoY + inHh, isoX - inHw, isoY, isoX + inHw, isoY);
            shapeRenderer.triangle(isoX, isoY - inHh, isoX - inHw, isoY, isoX + inHw, isoY);
            renderSynthwaveRevealOverlay(shapeRenderer, hw, hh);
            return;
        }

        // 2b. Pink Telegraph Warning Zones (safe, warn of upcoming red hazard)
        if (currentType == GridType.LIGHT_PINK || currentType == GridType.PINK) {
            float pulse = 0.90f + 0.10f * (float) Math.sin(pulseTimer * 2.5f);
            shapeRenderer.setColor(baseColor.r * pulse, baseColor.g * pulse, baseColor.b * pulse, 1f);
            shapeRenderer.triangle(isoX, isoY + hh, isoX - hw, isoY, isoX + hw, isoY);
            shapeRenderer.triangle(isoX, isoY - hh, isoX - hw, isoY, isoX + hw, isoY);

            float inHw = hw * 0.45f;
            float inHh = hh * 0.45f;
            if (currentType == GridType.LIGHT_PINK) {
                shapeRenderer.setColor(1f, 0.88f, 0.93f, 1f);
            } else {
                shapeRenderer.setColor(1f, 0.66f, 0.76f, 1f);
            }
            shapeRenderer.triangle(isoX, isoY + inHh, isoX - inHw, isoY, isoX + inHw, isoY);
            shapeRenderer.triangle(isoX, isoY - inHh, isoX - inHw, isoY, isoX + inHw, isoY);
            renderSynthwaveRevealOverlay(shapeRenderer, hw, hh);
            return;
        }

        // 3. Green Heal Zone / Teal Safe Hub
        if (currentType == GridType.GREEN || currentType == GridType.TEAL_HUB) {
            float pulse = 0.90f + 0.10f * (float) Math.sin(pulseTimer * 1.2f);
            if (currentType == GridType.TEAL_HUB) {
                shapeRenderer.setColor(baseColor.r * pulse, baseColor.g * pulse, baseColor.b * pulse, 1f);
            } else {
                shapeRenderer.setColor(baseColor.r * 0.7f, baseColor.g * pulse, baseColor.b * 0.7f, 1f);
            }
            shapeRenderer.triangle(isoX, isoY + hh, isoX - hw, isoY, isoX + hw, isoY);
            shapeRenderer.triangle(isoX, isoY - hh, isoX - hw, isoY, isoX + hw, isoY);

            // Inner safe diamond
            float inHw = hw * 0.45f;
            float inHh = hh * 0.45f;
            if (currentType == GridType.TEAL_HUB) {
                shapeRenderer.setColor(0.45f, 0.96f, 0.90f, 1f);
            } else {
                shapeRenderer.setColor(0.42f, 0.98f, 0.65f, 1f);
            }
            shapeRenderer.triangle(isoX, isoY + inHh, isoX - inHw, isoY, isoX + inHw, isoY);
            shapeRenderer.triangle(isoX, isoY - inHh, isoX - inHw, isoY, isoX + inHw, isoY);
            renderSynthwaveRevealOverlay(shapeRenderer, hw, hh);
            return;
        }

        // 4. Blue Collectible Zone
        if (currentType == GridType.BLUE) {
            float pulse = 0.82f + 0.18f * (float) Math.sin(pulseTimer);
            shapeRenderer.setColor(baseColor.r * pulse, baseColor.g * pulse, Math.min(1f, baseColor.b * (pulse + 0.1f)), 1f);
            shapeRenderer.triangle(isoX, isoY + hh, isoX - hw, isoY, isoX + hw, isoY);
            shapeRenderer.triangle(isoX, isoY - hh, isoX - hw, isoY, isoX + hw, isoY);

            // Inner glowing core
            float inHw = hw * 0.48f;
            float inHh = hh * 0.48f;
            shapeRenderer.setColor(0.65f, 0.92f, 1f, 1f);
            shapeRenderer.triangle(isoX, isoY + inHh, isoX - inHw, isoY, isoX + inHw, isoY);
            shapeRenderer.triangle(isoX, isoY - inHh, isoX - inHw, isoY, isoX + inHw, isoY);
            renderSynthwaveRevealOverlay(shapeRenderer, hw, hh);
            return;
        }

        // 5. Diamond Collectible Tile
        if (currentType == GridType.DIAMOND) {
            float pulse = 0.85f + 0.15f * (float) Math.sin(pulseTimer * 1.6f);
            // Outer glowing cyan diamond tile
            shapeRenderer.setColor(0.15f * pulse, 0.78f * pulse, 1f, 1f);
            shapeRenderer.triangle(isoX, isoY + hh, isoX - hw, isoY, isoX + hw, isoY);
            shapeRenderer.triangle(isoX, isoY - hh, isoX - hw, isoY, isoX + hw, isoY);

            // Mid faceted diamond
            float midHw = hw * 0.62f;
            float midHh = hh * 0.62f;
            shapeRenderer.setColor(0.55f, 0.96f, 1f, 1f);
            shapeRenderer.triangle(isoX, isoY + midHh, isoX - midHw, isoY, isoX + midHw, isoY);
            shapeRenderer.triangle(isoX, isoY - midHh, isoX - midHw, isoY, isoX + midHw, isoY);

            // Bright white sparkle core
            float coreHw = hw * 0.28f;
            float coreHh = hh * 0.28f;
            shapeRenderer.setColor(1f, 1f, 1f, 1f);
            shapeRenderer.triangle(isoX, isoY + coreHh, isoX - coreHw, isoY, isoX + coreHw, isoY);
            shapeRenderer.triangle(isoX, isoY - coreHh, isoX - coreHw, isoY, isoX + coreHw, isoY);
            renderSynthwaveRevealOverlay(shapeRenderer, hw, hh);
            return;
        }

        // Default
        shapeRenderer.setColor(baseColor);
        shapeRenderer.triangle(isoX, isoY + hh, isoX - hw, isoY, isoX + hw, isoY);
        shapeRenderer.triangle(isoX, isoY - hh, isoX - hw, isoY, isoX + hw, isoY);
        renderSynthwaveRevealOverlay(shapeRenderer, hw, hh);
    }

    private void renderSynthwaveRevealOverlay(ShapeRenderer sr, float hw, float hh) {
        if (synthwaveFlashTimer <= 0f) {
            return;
        }
        float alpha = Math.min(1f, synthwaveFlashTimer / Math.max(0.05f, synthwaveFlashDuration));
        int phase = Math.abs(col + row + (int) (pulseTimer * 1.6f)) % 4;
        float r;
        float g;
        float b;
        switch (phase) {
            case 0: // Neon Cyan
                r = 0.08f; g = 0.96f; b = 1.0f;
                break;
            case 1: // Synthwave Magenta
                r = 1.0f; g = 0.16f; b = 0.82f;
                break;
            case 2: // Electric Purple
                r = 0.64f; g = 0.20f; b = 1.0f;
                break;
            default: // Arcade Gold
                r = 1.0f; g = 0.86f; b = 0.24f;
                break;
        }

        // Translucent neon fill pulse
        sr.setColor(r, g, b, alpha * 0.42f);
        sr.triangle(isoX, isoY + hh, isoX - hw, isoY, isoX + hw, isoY);
        sr.triangle(isoX, isoY - hh, isoX - hw, isoY, isoX + hw, isoY);

        // Bright synthwave diamond outline
        float lineW = 1.8f + alpha * 1.6f;
        sr.setColor(r, g, b, alpha * 0.98f);
        sr.rectLine(isoX, isoY + hh, isoX + hw, isoY, lineW);
        sr.rectLine(isoX + hw, isoY, isoX, isoY - hh, lineW);
        sr.rectLine(isoX, isoY - hh, isoX - hw, isoY, lineW);
        sr.rectLine(isoX - hw, isoY, isoX, isoY + hh, lineW);
    }

    public int getCol() {
        return col;
    }

    public int getRow() {
        return row;
    }

    public float getX() {
        return isoX;
    }

    public float getY() {
        return isoY;
    }

    public float getIsoX() {
        return isoX;
    }

    public float getIsoY() {
        return isoY;
    }

    public float getTileWidth() {
        return tileWidth;
    }

    public float getTileHeight() {
        return tileHeight;
    }

    public float getSize() {
        return tileWidth;
    }

    public Rectangle getBounds() {
        return bounds;
    }

    public GridType getCurrentType() {
        return currentType;
    }

    public GridType getBaseType() {
        return baseType;
    }
}
