package com.ColorCaliber.frontend.state;

import com.ColorCaliber.frontend.entity.Bullet;
import com.ColorCaliber.frontend.entity.Enemy;
import com.ColorCaliber.frontend.entity.Player;
import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.manager.GameManager;
import com.ColorCaliber.frontend.state.round.RoundState;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector3;

import java.util.List;

public class PlayingState implements GameState {

    private final GameManager gameManager;

    public PlayingState(GameManager gameManager) {
        this.gameManager = gameManager;
    }

    @Override
    public void enter() {
        RoundState currentRound = gameManager.getRoundManager().getCurrentState();
        if (currentRound != null) {
            AudioManager.getInstance().playMusic(currentRound.getMusicPath(), true);
        } else {
            AudioManager.getInstance().playLevelMusic(gameManager.getCurrentRound());
        }
    }

    @Override
    public void handleInput(Vector3 mouseWorldPos) {
        if (gameManager.isShopOverlayOpen()) {
            // Lock standard gameplay controls while the Armory Intermission Shop is open
            gameManager.getPlayer().setInput(0f, 0f, mouseWorldPos.x, mouseWorldPos.y, false, false, false);
            float uiMouseX = Gdx.input.getX() * (GameManager.WORLD_WIDTH / Math.max(1f, Gdx.graphics.getWidth()));
            float uiMouseY = (Gdx.graphics.getHeight() - Gdx.input.getY()) * (GameManager.WORLD_HEIGHT / Math.max(1f, Gdx.graphics.getHeight()));
            gameManager.getHudFacade().getArenaShopOverlay().handleInput(gameManager, uiMouseX, uiMouseY);
            return;
        }

        float moveX = 0f;
        float moveY = 0f;

        if (Gdx.input.isKeyPressed(Input.Keys.A) || Gdx.input.isKeyPressed(Input.Keys.LEFT)) moveX -= 1f;
        if (Gdx.input.isKeyPressed(Input.Keys.D) || Gdx.input.isKeyPressed(Input.Keys.RIGHT)) moveX += 1f;
        if (Gdx.input.isKeyPressed(Input.Keys.S) || Gdx.input.isKeyPressed(Input.Keys.DOWN)) moveY -= 1f;
        if (Gdx.input.isKeyPressed(Input.Keys.W) || Gdx.input.isKeyPressed(Input.Keys.UP)) moveY += 1f;

        if (moveX != 0f && moveY != 0f) {
            float invLen = 1f / 1.41421356f;
            moveX *= invLen;
            moveY *= invLen;
        }

        boolean shootJustPressed = Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        boolean shootHeld = Gdx.input.isButtonPressed(Input.Buttons.LEFT);
        boolean dodgeRollPressed = Gdx.input.isKeyJustPressed(Input.Keys.SPACE);

        gameManager.getPlayer().setInput(moveX, moveY, mouseWorldPos.x, mouseWorldPos.y,
            shootJustPressed, shootHeld, dodgeRollPressed);

        if (gameManager.isWeaponShopUnlocked() || gameManager.isWeaponChoiceAvailable()) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1)) {
                gameManager.selectWeaponUpgrade(1);
            } else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_2)) {
                gameManager.selectWeaponUpgrade(2);
            }
        }
        if (gameManager.isDotShopUnlocked() && Gdx.input.isKeyJustPressed(Input.Keys.NUM_3)) {
            gameManager.selectDotUpgrade();
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.F1)) {
            gameManager.jumpToLevel(1);
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.F2)) {
            gameManager.jumpToLevel(2);
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.F3)) {
            gameManager.jumpToLevel(3);
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.F4)) {
            gameManager.jumpToLevel(4);
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.F7)) {
            gameManager.jumpToLevel(5);
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.F5)) {
            gameManager.onPlayerDeath();
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.F6)) {
            gameManager.onVictory();
        }
    }

    @Override
    public void update(float delta) {
        gameManager.updateGameplay(delta);
    }

    @Override
    public void renderWorldShapes(ShapeRenderer shapeRenderer) {
        gameManager.getGridArena().render(shapeRenderer);
        gameManager.getLevelPacingController().renderGroundEffects(shapeRenderer);

        List<Enemy> enemies = gameManager.getEnemyPool().getActiveObjects();
        for (int i = 0; i < enemies.size(); i++) {
            enemies.get(i).render(shapeRenderer);
        }

        List<Bullet> bullets = gameManager.getBulletPool().getActiveObjects();
        for (int i = 0; i < bullets.size(); i++) {
            bullets.get(i).render(shapeRenderer);
        }

        Player player = gameManager.getPlayer();
        float shadowW = player.getWidth() * (player.isDodgeRolling() ? 1.25f : 0.90f);
        float shadowH = player.getHeight() * (player.isDodgeRolling() ? 0.28f : 0.35f);
        shapeRenderer.setColor(0f, 0f, 0f, player.isDodgeRolling() ? 0.35f : 0.40f);
        shapeRenderer.ellipse(
            player.getCenterX() - shadowW * 0.5f,
            player.getY() + 2f - shadowH * 0.5f,
            shadowW,
            shadowH
        );

        player.render(shapeRenderer);
        gameManager.getLevelPacingController().renderLightBeams(shapeRenderer);
    }

    @Override
    public void renderWorldSprites(SpriteBatch spriteBatch) {
        List<Enemy> enemies = gameManager.getEnemyPool().getActiveObjects();
        Player player = gameManager.getPlayer();

        // Draw dying enemies first so they lie beneath standing sprites
        for (int i = 0; i < enemies.size(); i++) {
            Enemy enemy = enemies.get(i);
            if (enemy.isDying()) {
                enemy.render(spriteBatch);
            }
        }

        // Draw alive enemies behind the player (higher Y = further back)
        for (int i = 0; i < enemies.size(); i++) {
            Enemy enemy = enemies.get(i);
            if (!enemy.isDying() && enemy.getY() > player.getY()) {
                enemy.render(spriteBatch);
            }
        }

        player.render(spriteBatch);

        // Draw alive enemies in front of the player (lower or equal Y)
        for (int i = 0; i < enemies.size(); i++) {
            Enemy enemy = enemies.get(i);
            if (!enemy.isDying() && enemy.getY() <= player.getY()) {
                enemy.render(spriteBatch);
            }
        }

        // Render pixel-art bullet sprites on top of entities for high bullet-hell readability
        List<Bullet> bullets = gameManager.getBulletPool().getActiveObjects();
        for (int i = 0; i < bullets.size(); i++) {
            bullets.get(i).render(spriteBatch);
        }
    }

    @Override
    public void renderUiShapes(ShapeRenderer shapeRenderer) {
        // Pulsing crimson screen-edge vignette during the 5-second Boss warning intro
        float warn = gameManager.getLevelPacingController().getBossWarningIntensity();
        if (warn > 0.01f) {
            float w = GameManager.WORLD_WIDTH;
            float h = GameManager.WORLD_HEIGHT;
            float edge = 46f;
            shapeRenderer.setColor(0.95f, 0.06f, 0.16f, warn * 0.42f);
            shapeRenderer.rect(0f, 0f, w, edge);
            shapeRenderer.rect(0f, h - edge, w, edge);
            shapeRenderer.rect(0f, edge, edge, h - edge * 2f);
            shapeRenderer.rect(w - edge, edge, edge, h - edge * 2f);
        }
    }

    @Override
    public void renderUiSprites(SpriteBatch spriteBatch, BitmapFont font, GlyphLayout glyphLayout) {
        gameManager.getHudFacade().render(spriteBatch);
    }

    @Override
    public void exit() {
        gameManager.getLevelPacingController().unsubscribeFromBeats();
    }
}
