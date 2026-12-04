package com.ColorCaliber.frontend.state;

import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.manager.GameManager;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector3;

public class VictoryState implements GameState {

    private final GameManager gameManager;

    public VictoryState(GameManager gameManager) {
        this.gameManager = gameManager;
    }

    @Override
    public void enter() {
        AudioManager.getInstance().stopMusic();
        AudioManager.getInstance().playUpgradeSound();
        gameManager.getHudFacade().showRunEnd(
            true,
            gameManager.getFinalScore(),
            gameManager.getHighScore(),
            gameManager.getGlobalDiamonds(),
            gameManager.getElapsedTime(),
            1f
        );
    }

    @Override
    public void handleInput(Vector3 mouseWorldPos) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            gameManager.startNewGame();
        }
    }

    @Override
    public void update(float delta) {
        gameManager.updateVisualEffects(delta);
    }

    @Override
    public void renderWorldShapes(ShapeRenderer shapeRenderer) {
        gameManager.getGridArena().render(shapeRenderer);
    }

    @Override
    public void renderWorldSprites(SpriteBatch spriteBatch) {
        gameManager.getPlayer().render(spriteBatch);
    }

    @Override
    public void renderUiShapes(ShapeRenderer shapeRenderer) {
        shapeRenderer.setColor(0.02f, 0.06f, 0.08f, 0.38f);
        shapeRenderer.rect(0f, 0f, GameManager.WORLD_WIDTH, GameManager.WORLD_HEIGHT);

        float cardW = 640f;
        float cardH = 245f;
        float cardX = (GameManager.WORLD_WIDTH - cardW) * 0.5f;
        float cardY = GameManager.WORLD_HEIGHT * 0.33f;
        shapeRenderer.setColor(0.03f, 0.08f, 0.11f, 0.80f);
        shapeRenderer.rect(cardX, cardY, cardW, cardH);
        shapeRenderer.setColor(0.12f, 0.95f, 0.72f, 0.88f);
        shapeRenderer.rectLine(cardX, cardY, cardX + cardW, cardY, 2.2f);
        shapeRenderer.rectLine(cardX, cardY + cardH, cardX + cardW, cardY + cardH, 2.2f);
        shapeRenderer.rectLine(cardX, cardY, cardX, cardY + cardH, 2.2f);
        shapeRenderer.rectLine(cardX + cardW, cardY, cardX + cardW, cardY + cardH, 2.2f);
    }

    @Override
    public void renderUiSprites(SpriteBatch spriteBatch, BitmapFont font, GlyphLayout glyphLayout) {
        gameManager.getHudFacade().render(spriteBatch);
    }

    @Override
    public void exit() {
    }
}
