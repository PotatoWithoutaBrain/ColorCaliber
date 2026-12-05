package com.ColorCaliber.frontend.state;

import com.ColorCaliber.frontend.manager.GameManager;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector3;

/**
 * Top-level State pattern stub between MainMenuState and GameplayState (PlayingState).
 * Immediately transitions into gameplay until the intro cutscene is implemented.
 */
public class IntroCutsceneState implements GameState {

    private final GameManager gameManager;
    private final String optionalNotice;
    private boolean transitioned;

    public IntroCutsceneState(GameManager gameManager) {
        this(gameManager, null);
    }

    public IntroCutsceneState(GameManager gameManager, String optionalNotice) {
        this.gameManager = gameManager;
        this.optionalNotice = optionalNotice;
        this.transitioned = false;
    }

    @Override
    public void enter() {
        // TODO: Implement intro cutscene playback (video / animated storyboard / skip prompt)
        transitionToGameplay();
    }

    private void transitionToGameplay() {
        if (transitioned) {
            return;
        }
        transitioned = true;
        gameManager.startNewGame();
        if (optionalNotice != null && !optionalNotice.isEmpty()) {
            gameManager.showNotification(optionalNotice, 2.5f);
        }
    }

    @Override
    public void handleInput(Vector3 mouseWorldPos) {
    }

    @Override
    public void update(float delta) {
        if (!transitioned) {
            transitionToGameplay();
        }
    }

    @Override
    public void renderWorldShapes(ShapeRenderer shapeRenderer) {
    }

    @Override
    public void renderWorldSprites(SpriteBatch spriteBatch) {
    }

    @Override
    public void renderUiShapes(ShapeRenderer shapeRenderer) {
    }

    @Override
    public void renderUiSprites(SpriteBatch spriteBatch, BitmapFont font, GlyphLayout glyphLayout) {
    }

    @Override
    public void exit() {
    }
}
