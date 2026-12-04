package com.ColorCaliber.frontend.hud;

import com.ColorCaliber.frontend.manager.AssetManager;
import com.ColorCaliber.frontend.manager.GameManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/**
 * Active gameplay HUD state rendering corner widgets while leaving the central arena clear.
 */
public class CombatHudState implements HudState {

    private final GlyphLayout shopLayout = new GlyphLayout();

    @Override
    public void enter(HudFacade context) {
    }

    @Override
    public void update(HudFacade context, float delta) {
        context.getCombatHudGroup().update(delta);
    }

    @Override
    public void render(HudFacade context, SpriteBatch batch) {
        context.getCombatHudGroup().render(batch);
        renderShopPrompt(context, batch);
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
