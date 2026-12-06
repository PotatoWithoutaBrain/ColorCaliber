package com.ColorCaliber.frontend.hud;

import com.ColorCaliber.frontend.manager.AssetManager;
import com.ColorCaliber.frontend.manager.GameManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * End-of-run HUD state displaying {@code GAME OVER} or {@code STAGE CLEAR}
 * summary stats with {@code PixeloidSans-Bold}.
 */
public class RunEndHudState implements HudState {

    private final GlyphLayout titleLayout = new GlyphLayout();
    private final GlyphLayout statsLayout = new GlyphLayout();
    private final GlyphLayout diamondLayout = new GlyphLayout();
    private final GlyphLayout promptLayout = new GlyphLayout();

    private boolean victory;
    private long finalScore;
    private long highScore;
    private int diamondsCollected;
    private float elapsedTime;
    private float overlayAlpha = 1f;

    public void configure(boolean victory, long finalScore, long highScore,
                          int diamondsCollected, float elapsedTime, float overlayAlpha) {
        this.victory = victory;
        this.finalScore = finalScore;
        this.highScore = highScore;
        this.diamondsCollected = diamondsCollected;
        this.elapsedTime = elapsedTime;
        this.overlayAlpha = overlayAlpha;
    }

    public void setOverlayAlpha(float overlayAlpha) {
        this.overlayAlpha = overlayAlpha;
    }

    @Override
    public void enter(HudFacade context) {
    }

    @Override
    public void update(HudFacade context, float delta) {
    }

    @Override
    public void render(HudFacade context, SpriteBatch batch) {
        if (overlayAlpha <= 0.001f) {
            return;
        }

        AssetManager assets = AssetManager.getInstance();
        BitmapFont titleFont = assets.getHudTitleFont();
        BitmapFont statsFont = assets.getHudCounterFont();
        BitmapFont promptFont = assets.getHudBannerSubFont();

        String title = victory ? "STAGE CLEAR" : "GAME OVER";
        if (victory) {
            titleFont.setColor(0.24f, 0.98f, 0.66f, overlayAlpha);
        } else {
            titleFont.setColor(1.0f, 0.26f, 0.30f, overlayAlpha);
        }
        titleLayout.setText(titleFont, title);
        titleFont.draw(
            batch,
            titleLayout,
            (GameManager.WORLD_WIDTH - titleLayout.width) * 0.5f,
            GameManager.WORLD_HEIGHT * 0.625f
        );
        titleFont.setColor(Color.WHITE);

        // Draw empty heart row from All.png on Game Over
        if (!victory) {
            TextureRegion[] hearts = assets.getHeartRegions();
            if (hearts != null && hearts.length > 0 && hearts[0] != null) {
                TextureRegion emptyHeart = hearts[0];
                int heartCount = 4;
                float heartSize = 24f;
                float heartGap = 8f;
                float totalHeartsW = heartCount * heartSize + (heartCount - 1) * heartGap;
                float heartStartX = (GameManager.WORLD_WIDTH - totalHeartsW) * 0.5f;
                float heartY = GameManager.WORLD_HEIGHT * 0.525f;
                batch.setColor(1f, 0.45f, 0.48f, overlayAlpha);
                for (int i = 0; i < heartCount; i++) {
                    batch.draw(emptyHeart, heartStartX + i * (heartSize + heartGap), heartY, heartSize, heartSize);
                }
                batch.setColor(Color.WHITE);
            }
        }

        String statsText = victory
            ? String.format("SCORE: %d  |  HIGH: %d  |  TIME: %.1fs", finalScore, highScore, elapsedTime)
            : String.format("FINAL SCORE: %d  |  HIGH SCORE: %d", finalScore, highScore);
        statsFont.setColor(1.0f, 0.88f, 0.34f, overlayAlpha);
        statsLayout.setText(statsFont, statsText);
        statsFont.draw(
            batch,
            statsLayout,
            (GameManager.WORLD_WIDTH - statsLayout.width) * 0.5f,
            GameManager.WORLD_HEIGHT * 0.495f
        );

        String diamondText = "DIAMONDS: " + diamondsCollected;
        statsFont.setColor(0.22f, 0.91f, 1.0f, overlayAlpha);
        diamondLayout.setText(statsFont, diamondText);
        TextureRegion diamondIcon = assets.getBlueDiamondRegion();
        if (diamondIcon != null) {
            float iconScale = 1.0f;
            float iconW = diamondIcon.getRegionWidth() * iconScale;
            float iconH = diamondIcon.getRegionHeight() * iconScale;
            float totalW = iconW + 8f + diamondLayout.width;
            float startX = (GameManager.WORLD_WIDTH - totalW) * 0.5f;
            float textY = GameManager.WORLD_HEIGHT * 0.440f;
            batch.setColor(1f, 1f, 1f, overlayAlpha);
            batch.draw(diamondIcon, startX, textY - iconH * 0.78f, iconW, iconH);
            batch.setColor(Color.WHITE);
            statsFont.draw(batch, diamondLayout, startX + iconW + 8f, textY);
        } else {
            statsFont.draw(
                batch,
                diamondLayout,
                (GameManager.WORLD_WIDTH - diamondLayout.width) * 0.5f,
                GameManager.WORLD_HEIGHT * 0.440f
            );
        }
        statsFont.setColor(Color.WHITE);

        String prompt = victory ? "PRESS [R] TO PLAY AGAIN" : "PRESS [R] RESTART   |   [M] MAIN MENU";
        promptFont.setColor(1f, 1f, 1f, overlayAlpha);
        promptLayout.setText(promptFont, prompt);
        promptFont.draw(
            batch,
            promptLayout,
            (GameManager.WORLD_WIDTH - promptLayout.width) * 0.5f,
            GameManager.WORLD_HEIGHT * 0.365f
        );
        promptFont.setColor(Color.WHITE);
    }

    @Override
    public void exit(HudFacade context) {
    }
}
