package com.ColorCaliber.frontend.state;

import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.manager.GameManager;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;

/**
 * Default boot-up Main Menu state for ColorCaliber.
 * Transitions to {@link IntroCutsceneState} -> {@link PlayingState} when the player presses Start.
 */
public class MainMenuState implements GameState {

    private final GameManager gameManager;
    private float pulseTimer;

    public MainMenuState(GameManager gameManager) {
        this.gameManager = gameManager;
        this.pulseTimer = 0f;
    }

    @Override
    public void enter() {
        AudioManager.getInstance().stopMusic();
        gameManager.getLevelPacingController().reset();
    }

    @Override
    public void handleInput(Vector3 mouseWorldPos) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
                || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)
                || Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            gameManager.getStateManager().setState(new IntroCutsceneState(gameManager));
        }
    }

    @Override
    public void update(float delta) {
        pulseTimer += delta;
        gameManager.updateVisualEffects(delta);
    }

    @Override
    public void renderWorldShapes(ShapeRenderer shapeRenderer) {
    }

    @Override
    public void renderWorldSprites(SpriteBatch spriteBatch) {
    }

    @Override
    public void renderUiShapes(ShapeRenderer sr) {
        sr.setColor(0.04f, 0.015f, 0.10f, 0.58f);
        sr.rect(0f, 0f, GameManager.WORLD_WIDTH, GameManager.WORLD_HEIGHT);

        float btnW = 380f;
        float btnH = 62f;
        float btnX = (GameManager.WORLD_WIDTH - btnW) * 0.5f;
        float btnY = 230f;
        float pulse = 0.85f + 0.15f * MathUtils.sin(pulseTimer * 4.5f);

        sr.setColor(0.95f * pulse, 0.14f, 0.58f, 0.88f);
        sr.rect(btnX, btnY, btnW, btnH);

        sr.setColor(0.08f, 0.96f, 1.0f, 0.95f);
        sr.rectLine(btnX, btnY, btnX + btnW, btnY, 2.5f);
        sr.rectLine(btnX, btnY + btnH, btnX + btnW, btnY + btnH, 2.5f);
        sr.rectLine(btnX, btnY, btnX, btnY + btnH, 2.5f);
        sr.rectLine(btnX + btnW, btnY, btnX + btnW, btnY + btnH, 2.5f);
    }

    @Override
    public void renderUiSprites(SpriteBatch batch, BitmapFont font, GlyphLayout layout) {
        font.getData().setScale(3.6f);
        String title = "COLOR CALIBER";
        layout.setText(font, title);
        float titleX = (GameManager.WORLD_WIDTH - layout.width) * 0.5f;
        float titleY = GameManager.WORLD_HEIGHT - 140f;
        font.setColor(1.0f, 0.15f, 0.65f, 0.85f);
        font.draw(batch, title, titleX + 3f, titleY - 3f);
        font.setColor(1.0f, 0.88f, 0.30f, 1f);
        font.draw(batch, title, titleX, titleY);

        font.getData().setScale(1.25f);
        font.setColor(0.20f, 0.95f, 1.0f, 0.95f);
        String sub = "SYNTHWAVE ISOMETRIC BULLET HELL";
        layout.setText(font, sub);
        font.draw(batch, sub, (GameManager.WORLD_WIDTH - layout.width) * 0.5f, titleY - 64f);

        font.getData().setScale(1.45f);
        font.setColor(Color.WHITE);
        String startText = "PRESS [ENTER] OR CLICK TO START";
        layout.setText(font, startText);
        font.draw(batch, startText, (GameManager.WORLD_WIDTH - layout.width) * 0.5f, 270f);

        font.getData().setScale(1.0f);
        font.setColor(0.76f, 0.72f, 0.90f, 0.90f);
        String controls = "WASD Move  |  Mouse Aim & Shoot  |  SPACE Dodge Roll  |  [1]/[2] Gun Shop";
        layout.setText(font, controls);
        font.draw(batch, controls, (GameManager.WORLD_WIDTH - layout.width) * 0.5f, 120f);
    }

    @Override
    public void exit() {
    }
}
