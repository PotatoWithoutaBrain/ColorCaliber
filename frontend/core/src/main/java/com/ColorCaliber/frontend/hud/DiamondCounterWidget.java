package com.ColorCaliber.frontend.hud;

import com.ColorCaliber.frontend.manager.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;

/**
 * Renders the Blue Diamond icon from {@code All.png} alongside the current diamond count,
 * playing a brief scale pop whenever a diamond is collected.
 */
public class DiamondCounterWidget extends HudWidget {

    private static final Color CYAN_TEXT = new Color(0.220f, 0.910f, 1.0f, 1f); // #38E8FF
    private static final float POP_DURATION = 0.22f;

    private final GlyphLayout glyphLayout = new GlyphLayout();
    private int diamonds = 0;
    private String diamondText = "0";
    private float popTimer = 0f;

    public DiamondCounterWidget(float x, float y) {
        super(x, y, 120f, AssetManager.DIAMOND_H);
    }

    public void setDiamonds(int newDiamonds) {
        if (newDiamonds > this.diamonds) {
            this.popTimer = POP_DURATION;
        }
        this.diamonds = Math.max(0, newDiamonds);
        this.diamondText = String.valueOf(this.diamonds);
    }

    @Override
    public void update(float delta) {
        if (popTimer > 0f) {
            popTimer = Math.max(0f, popTimer - delta);
        }
    }

    @Override
    public void render(SpriteBatch batch) {
        AssetManager assets = AssetManager.getInstance();
        TextureRegion diamondIcon = assets.getBlueDiamondRegion();
        BitmapFont font = assets.getHudCounterFont();

        float popScale = 1f;
        if (popTimer > 0f) {
            float progress = popTimer / POP_DURATION;
            popScale = 1f + 0.28f * MathUtils.sin(progress * MathUtils.PI);
        }

        float iconW = AssetManager.DIAMOND_W;
        float iconH = AssetManager.DIAMOND_H;
        if (diamondIcon != null) {
            float scaledW = iconW * popScale;
            float scaledH = iconH * popScale;
            float drawX = x - (scaledW - iconW) * 0.5f;
            float drawY = y - (scaledH - iconH) * 0.5f;
            batch.setColor(Color.WHITE);
            batch.draw(diamondIcon, drawX, drawY, scaledW, scaledH);
        }

        font.setColor(CYAN_TEXT);
        glyphLayout.setText(font, diamondText);
        float textX = x + iconW + 10f;
        float textY = y + (iconH + glyphLayout.height) * 0.5f;
        font.draw(batch, glyphLayout, textX, textY);
        font.setColor(Color.WHITE);
    }
}
