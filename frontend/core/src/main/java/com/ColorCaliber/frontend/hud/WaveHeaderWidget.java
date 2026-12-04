package com.ColorCaliber.frontend.hud;

import com.ColorCaliber.frontend.manager.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/**
 * Top-right header widget displaying {@code LVL <current> / <max>} in gold
 * and {@code WAVE <current> / <max>} (or boss/countdown status) in coral-pink.
 */
public class WaveHeaderWidget extends HudWidget {

    private static final Color LEVEL_GOLD = new Color(1.0f, 0.835f, 0.310f, 1f);
    private static final Color WAVE_CORAL = new Color(0.98f, 0.45f, 0.56f, 1f);

    private final GlyphLayout levelLayout = new GlyphLayout();
    private final GlyphLayout waveLayout = new GlyphLayout();

    private final float rightEdgeX;
    private String levelText = "LVL 1 / 5";
    private String waveText = "WAVE 1 / 3";
    private String overrideWaveText = null;

    public WaveHeaderWidget(float rightEdgeX, float topY) {
        super(rightEdgeX - 220f, topY, 220f, 48f);
        this.rightEdgeX = rightEdgeX;
    }

    public void setWaveInfo(int level, int maxLevel, int wave, int maxWave) {
        this.levelText = "LVL " + level + " / " + maxLevel;
        this.waveText = "WAVE " + wave + " / " + maxWave;
    }

    public void setOverrideWaveText(String overrideWaveText) {
        this.overrideWaveText = overrideWaveText;
    }

    @Override
    public void update(float delta) {
    }

    @Override
    public void render(SpriteBatch batch) {
        AssetManager assets = AssetManager.getInstance();
        BitmapFont levelFont = assets.getHudCounterFont();
        BitmapFont waveFont = assets.getHudSmallFont();

        levelFont.setColor(LEVEL_GOLD);
        levelLayout.setText(levelFont, levelText);
        levelFont.draw(batch, levelLayout, rightEdgeX - levelLayout.width, y);
        levelFont.setColor(Color.WHITE);

        String displayWave = (overrideWaveText != null && !overrideWaveText.isEmpty())
            ? overrideWaveText
            : waveText;
        waveFont.setColor(WAVE_CORAL);
        waveLayout.setText(waveFont, displayWave);
        waveFont.draw(batch, waveLayout, rightEdgeX - waveLayout.width, y - 28f);
        waveFont.setColor(Color.WHITE);
    }
}
