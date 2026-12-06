package com.ColorCaliber.frontend.hud;

import com.ColorCaliber.frontend.manager.AssetManager;
import com.ColorCaliber.frontend.manager.GameManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;

/**
 * Animated banner HUD state for incoming level, wave, and boss announcements.
 * Keeps combat corner widgets visible and returns to {@link CombatHudState} when finished.
 */
public class BannerTransitionState implements HudState {

    private static final float IN_DURATION = 0.28f;
    private static final float HOLD_DURATION = 1.65f;
    private static final float OUT_DURATION = 0.35f;
    private static final float TOTAL_DURATION = IN_DURATION + HOLD_DURATION + OUT_DURATION;

    private final GlyphLayout titleLayout = new GlyphLayout();
    private final GlyphLayout subtitleLayout = new GlyphLayout();

    private String title = "";
    private String subtitle = "";
    private float elapsed = 0f;

    public void configure(String title, String subtitle) {
        this.title = title != null ? title : "";
        this.subtitle = subtitle != null ? subtitle : "";
        this.elapsed = 0f;
    }

    @Override
    public void enter(HudFacade context) {
        this.elapsed = 0f;
    }

    @Override
    public void update(HudFacade context, float delta) {
        context.getCombatHudGroup().update(delta);
        context.getDialogueBoxWidget().update(delta);
        elapsed += delta;
        if (elapsed >= TOTAL_DURATION) {
            context.returnToCombatState();
        }
    }

    @Override
    public void render(HudFacade context, SpriteBatch batch) {
        context.getCombatHudGroup().render(batch);
        context.getCombatState().renderTutorialObjectiveHint(context, batch);

        String shopPrompt = context.getShopPromptText();
        if (shopPrompt != null && !shopPrompt.isEmpty()) {
            context.getCombatState().renderShopPrompt(context, batch);
        }
        context.getDialogueBoxWidget().render(batch);

        float alpha;
        float slideOffsetY = 0f;
        if (elapsed < IN_DURATION) {
            float t = Interpolation.pow3Out.apply(MathUtils.clamp(elapsed / IN_DURATION, 0f, 1f));
            alpha = t;
            slideOffsetY = (1f - t) * 18f;
        } else if (elapsed < IN_DURATION + HOLD_DURATION) {
            alpha = 1f;
        } else {
            float t = MathUtils.clamp((elapsed - IN_DURATION - HOLD_DURATION) / OUT_DURATION, 0f, 1f);
            alpha = 1f - t;
            slideOffsetY = -t * 10f;
        }

        if (alpha <= 0.01f) {
            return;
        }

        AssetManager assets = AssetManager.getInstance();
        BitmapFont titleFont = assets.getHudTitleFont();
        BitmapFont subFont = assets.getHudBannerSubFont();

        if (!title.isEmpty()) {
            titleFont.setColor(1.0f, 0.86f, 0.28f, alpha);
            titleLayout.setText(titleFont, title);
            float tx = (GameManager.WORLD_WIDTH - titleLayout.width) * 0.5f;
            float ty = GameManager.WORLD_HEIGHT - 42f + slideOffsetY;
            titleFont.draw(batch, titleLayout, tx, ty);
            titleFont.setColor(Color.WHITE);
        }

        if (!subtitle.isEmpty()) {
            subFont.setColor(0.32f, 0.94f, 1.0f, alpha);
            subtitleLayout.setText(subFont, subtitle);
            float sx = (GameManager.WORLD_WIDTH - subtitleLayout.width) * 0.5f;
            float sy = GameManager.WORLD_HEIGHT - 84f + slideOffsetY;
            subFont.draw(batch, subtitleLayout, sx, sy);
            subFont.setColor(Color.WHITE);
        }
    }

    @Override
    public void exit(HudFacade context) {
    }
}
