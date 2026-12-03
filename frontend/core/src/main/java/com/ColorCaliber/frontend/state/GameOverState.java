package com.ColorCaliber.frontend.state;

import com.ColorCaliber.frontend.entity.Enemy;
import com.ColorCaliber.frontend.entity.Player;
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

import java.util.List;

public class GameOverState implements GameState {

    private static final float GAME_OVER_CARD_DELAY = 2.8f;
    private static final float CARD_FADE_DURATION = 0.45f;
    private static final float PLAYER_FADE_DURATION = 1.2f;

    private final GameManager gameManager;
    private float stateTimer;

    public GameOverState(GameManager gameManager) {
        this.gameManager = gameManager;
        this.stateTimer = 0f;
    }

    @Override
    public void enter() {
        this.stateTimer = 0f;
        AudioManager.getInstance().stopMusic();
        AudioManager.getInstance().playPlayerDeathSound();
    }

    @Override
    public void handleInput(Vector3 mouseWorldPos) {
        if (stateTimer >= GAME_OVER_CARD_DELAY && Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            gameManager.startNewGame();
        }
    }

    @Override
    public void update(float delta) {
        stateTimer += delta;
        gameManager.updateDeathSequence(delta);
    }

    @Override
    public void renderWorldShapes(ShapeRenderer shapeRenderer) {
        gameManager.getGridArena().render(shapeRenderer);

        List<Enemy> enemies = gameManager.getEnemyPool().getActiveObjects();
        for (int i = 0; i < enemies.size(); i++) {
            enemies.get(i).render(shapeRenderer);
        }

        float playerAlpha = MathUtils.clamp(1f - stateTimer / PLAYER_FADE_DURATION, 0f, 1f);
        if (playerAlpha > 0.01f) {
            Player player = gameManager.getPlayer();
            float shadowW = player.getWidth() * 0.90f;
            float shadowH = player.getHeight() * 0.35f;
            shapeRenderer.setColor(0f, 0f, 0f, 0.40f * playerAlpha);
            shapeRenderer.ellipse(
                player.getCenterX() - shadowW * 0.5f,
                player.getY() + 2f - shadowH * 0.5f,
                shadowW,
                shadowH
            );
        }
    }

    @Override
    public void renderWorldSprites(SpriteBatch spriteBatch) {
        List<Enemy> enemies = gameManager.getEnemyPool().getActiveObjects();
        Player player = gameManager.getPlayer();

        for (int i = 0; i < enemies.size(); i++) {
            Enemy enemy = enemies.get(i);
            if (enemy.isDying()) {
                enemy.render(spriteBatch);
            }
        }

        for (int i = 0; i < enemies.size(); i++) {
            Enemy enemy = enemies.get(i);
            if (!enemy.isDying() && enemy.getY() > player.getY()) {
                enemy.render(spriteBatch);
            }
        }

        float playerAlpha = MathUtils.clamp(1f - stateTimer / PLAYER_FADE_DURATION, 0f, 1f);
        if (playerAlpha > 0.01f && player.getDirectionalAnimation() != null) {
            float drawW = 48f;
            float drawH = 48f;
            float drawX = player.getX() + (player.getWidth() - drawW) * 0.5f;
            float drawY = player.getY();
            spriteBatch.setColor(1f, 0.30f, 0.30f, playerAlpha);
            player.getDirectionalAnimation().draw(spriteBatch, drawX, drawY, drawW, drawH);
            spriteBatch.setColor(Color.WHITE);
        }

        for (int i = 0; i < enemies.size(); i++) {
            Enemy enemy = enemies.get(i);
            if (!enemy.isDying() && enemy.getY() <= player.getY()) {
                enemy.render(spriteBatch);
            }
        }
    }

    private float getCardAlpha() {
        if (stateTimer < GAME_OVER_CARD_DELAY) {
            return 0f;
        }
        return MathUtils.clamp((stateTimer - GAME_OVER_CARD_DELAY) / CARD_FADE_DURATION, 0f, 1f);
    }

    @Override
    public void renderUiShapes(ShapeRenderer shapeRenderer) {
        float alpha = getCardAlpha();
        if (alpha <= 0.001f) {
            return;
        }

        shapeRenderer.setColor(0.08f, 0.01f, 0.03f, 0.42f * alpha);
        shapeRenderer.rect(0f, 0f, GameManager.WORLD_WIDTH, GameManager.WORLD_HEIGHT);

        float cardW = 540f;
        float cardH = 220f;
        float cardX = (GameManager.WORLD_WIDTH - cardW) * 0.5f;
        float cardY = GameManager.WORLD_HEIGHT * 0.34f;
        shapeRenderer.setColor(0.06f, 0.02f, 0.08f, 0.80f * alpha);
        shapeRenderer.rect(cardX, cardY, cardW, cardH);
        shapeRenderer.setColor(1f, 0.16f, 0.28f, 0.85f * alpha);
        shapeRenderer.rectLine(cardX, cardY, cardX + cardW, cardY, 2.2f);
        shapeRenderer.rectLine(cardX, cardY + cardH, cardX + cardW, cardY + cardH, 2.2f);
        shapeRenderer.rectLine(cardX, cardY, cardX, cardY + cardH, 2.2f);
        shapeRenderer.rectLine(cardX + cardW, cardY, cardX + cardW, cardY + cardH, 2.2f);
    }

    @Override
    public void renderUiSprites(SpriteBatch spriteBatch, BitmapFont font, GlyphLayout glyphLayout) {
        float alpha = getCardAlpha();
        if (alpha <= 0.001f) {
            return;
        }

        font.getData().setScale(2.6f);
        font.setColor(1f, 0.25f, 0.28f, alpha);
        String title = "GAME OVER";
        glyphLayout.setText(font, title);
        font.draw(spriteBatch, title,
            (GameManager.WORLD_WIDTH - glyphLayout.width) * 0.5f,
            GameManager.WORLD_HEIGHT * 0.57f);

        font.getData().setScale(1.2f);
        font.setColor(Color.LIGHT_GRAY.r, Color.LIGHT_GRAY.g, Color.LIGHT_GRAY.b, alpha);
        String scoreText = "Final Score: " + gameManager.getFinalScore() + " | High Score: " + gameManager.getHighScore();
        glyphLayout.setText(font, scoreText);
        font.draw(spriteBatch, scoreText,
            (GameManager.WORLD_WIDTH - glyphLayout.width) * 0.5f,
            GameManager.WORLD_HEIGHT * 0.48f);

        font.getData().setScale(1.4f);
        font.setColor(1f, 1f, 1f, alpha);
        String prompt = "Press R to Restart";
        glyphLayout.setText(font, prompt);
        font.draw(spriteBatch, prompt,
            (GameManager.WORLD_WIDTH - glyphLayout.width) * 0.5f,
            GameManager.WORLD_HEIGHT * 0.40f);
    }

    @Override
    public void exit() {
    }
}
