package com.ColorCaliber.frontend.hud;

import com.ColorCaliber.frontend.manager.AssetManager;
import com.ColorCaliber.frontend.manager.GameManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * Active gameplay HUD state rendering corner widgets while leaving the central arena clear.
 */
public class CombatHudState implements HudState {

    private final GlyphLayout shopLayout = new GlyphLayout();
    private final GlyphLayout hintLayout = new GlyphLayout();
    private final GlyphLayout skipLayout = new GlyphLayout();
    private final GlyphLayout nextWaveLayout = new GlyphLayout();

    @Override
    public void enter(HudFacade context) {
    }

    @Override
    public void update(HudFacade context, float delta) {
        context.getCombatHudGroup().update(delta);
        context.getDialogueBoxWidget().update(delta);
    }

    @Override
    public void render(HudFacade context, SpriteBatch batch) {
        context.getCombatHudGroup().render(batch);
        renderNextWaveOverdriveTimer(context, batch);
        renderTutorialObjectiveHint(context, batch);
        renderShopPrompt(context, batch);
        context.getDialogueBoxWidget().render(batch);
    }

    protected void renderNextWaveOverdriveTimer(HudFacade context, SpriteBatch batch) {
        String text = context.getNextWaveTimerText();
        if (text == null || text.isEmpty() || context.getDialogueBoxWidget().isVisible()) {
            return;
        }
        BitmapFont font = AssetManager.getInstance().getHudCounterFont();
        if (font == null) {
            return;
        }
        nextWaveLayout.setText(font, text);
        float textX = (GameManager.WORLD_WIDTH - nextWaveLayout.width) * 0.5f;
        float textY = GameManager.WORLD_HEIGHT - 24f;
        // Retro orange top-middle overdrive timer
        font.setColor(1.0f, 0.56f, 0.12f, 1.0f);
        font.draw(batch, nextWaveLayout, textX, textY);
        font.setColor(Color.WHITE);
    }

    protected void renderTutorialObjectiveHint(HudFacade context, SpriteBatch batch) {
        if (context.getDialogueBoxWidget().isVisible()) {
            return;
        }
        String hint = context.getTutorialObjectiveHint();
        if (hint == null || hint.isEmpty()) {
            return;
        }
        AssetManager assets = AssetManager.getInstance();
        BitmapFont font = assets.getHudSmallFont();
        TextureRegion px = assets.getWhitePixelRegion();

        String skipBadge = "[ESC / TAB] SKIP TUTORIAL";
        hintLayout.setText(font, hint);
        skipLayout.setText(font, skipBadge);

        float boxW = Math.max(hintLayout.width, skipLayout.width) + 32f;
        float boxH = 44f;
        float boxX = (GameManager.WORLD_WIDTH - boxW) * 0.5f;
        float boxY = GameManager.WORLD_HEIGHT - 56f;

        if (px != null) {
            batch.setColor(0.03f, 0.03f, 0.10f, 0.86f);
            batch.draw(px, boxX, boxY, boxW, boxH);
            batch.setColor(0.08f, 0.96f, 1.0f, 0.85f);
            batch.draw(px, boxX, boxY, boxW, 2f);
            batch.draw(px, boxX, boxY + boxH - 2f, boxW, 2f);
            batch.draw(px, boxX, boxY, 2f, boxH);
            batch.draw(px, boxX + boxW - 2f, boxY, 2f, boxH);
            batch.setColor(Color.WHITE);
        }

        font.setColor(1.0f, 0.88f, 0.34f, 1f);
        font.draw(batch, hintLayout, (GameManager.WORLD_WIDTH - hintLayout.width) * 0.5f, boxY + boxH - 9f);

        font.setColor(0.55f, 0.90f, 1.0f, 0.88f);
        font.draw(batch, skipLayout, (GameManager.WORLD_WIDTH - skipLayout.width) * 0.5f, boxY + 17f);
        font.setColor(Color.WHITE);
    }

    protected void renderShopPrompt(HudFacade context, SpriteBatch batch) {
        String shopPrompt = context.getShopPromptText();
        if (shopPrompt == null || shopPrompt.isEmpty()) {
            return;
        }
        BitmapFont font = AssetManager.getInstance().getHudSmallFont();
        if (context.isShopAffordable()) {
            font.setColor(0.28f, 1.0f, 0.72f, 1.0f);
        } else {
            font.setColor(0.76f, 0.82f, 0.92f, 0.92f);
        }
        shopLayout.setText(font, shopPrompt);
        float textX = (GameManager.WORLD_WIDTH - shopLayout.width) * 0.5f;
        font.draw(batch, shopLayout, textX, 30f);
        font.setColor(Color.WHITE);
    }

    @Override
    public void exit(HudFacade context) {
    }
}
