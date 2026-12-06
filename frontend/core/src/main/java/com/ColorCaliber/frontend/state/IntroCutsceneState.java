package com.ColorCaliber.frontend.state;

import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.manager.GameManager;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.video.VideoPlayer;
import com.badlogic.gdx.video.VideoPlayerCreator;

/**
 * Top-level State pattern implementation between MainMenuState and GameplayState (PlayingState).
 * Plays an intro WebM cutscene (1280x720) with audio via gdx-video and supports skipping into gameplay.
 */
public class IntroCutsceneState implements GameState {

    private static final String DEFAULT_CUTSCENE_PATH = "cutscene.webm";
    private static final float SKIP_INPUT_GUARD_SECONDS = 0.3f;

    private final GameManager gameManager;
    private final String optionalNotice;
    private final String cutscenePath;

    private VideoPlayer videoPlayer;
    private float elapsedTime;
    private volatile boolean videoCompleted;
    private boolean transitioned;

    public IntroCutsceneState(GameManager gameManager) {
        this(gameManager, null, DEFAULT_CUTSCENE_PATH);
    }

    public IntroCutsceneState(GameManager gameManager, String optionalNotice) {
        this(gameManager, optionalNotice, DEFAULT_CUTSCENE_PATH);
    }

    public IntroCutsceneState(GameManager gameManager, String optionalNotice, String cutscenePath) {
        this.gameManager = gameManager;
        this.optionalNotice = optionalNotice;
        this.cutscenePath = cutscenePath;
        this.elapsedTime = 0f;
        this.videoCompleted = false;
        this.transitioned = false;
    }

    @Override
    public void enter() {
        AudioManager.getInstance().stopMusic();
        elapsedTime = 0f;
        videoCompleted = false;
        transitioned = false;

        if (Gdx.files == null) {
            transitionToGameplay();
            return;
        }

        FileHandle videoFile = Gdx.files.internal(cutscenePath);
        if (!videoFile.exists()) {
            Gdx.app.log("IntroCutsceneState", "Cutscene file not found (" + cutscenePath + "); skipping to gameplay.");
            transitionToGameplay();
            return;
        }

        try {
            videoPlayer = VideoPlayerCreator.createVideoPlayer();
            if (videoPlayer == null) {
                Gdx.app.error("IntroCutsceneState", "VideoPlayerCreator returned null; skipping to gameplay.");
                transitionToGameplay();
                return;
            }
            videoPlayer.setOnCompletionListener(file -> videoCompleted = true);
            boolean started = videoPlayer.play(videoFile);
            if (!started) {
                Gdx.app.error("IntroCutsceneState", "Failed to start cutscene playback: " + cutscenePath);
                disposeVideoPlayer();
                transitionToGameplay();
            }
        } catch (Throwable t) {
            Gdx.app.error("IntroCutsceneState", "Error playing cutscene: " + cutscenePath, t);
            disposeVideoPlayer();
            transitionToGameplay();
        }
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

    private void disposeVideoPlayer() {
        if (videoPlayer != null) {
            try {
                videoPlayer.stop();
            } catch (Exception ignored) {
            }
            try {
                videoPlayer.dispose();
            } catch (Exception ignored) {
            }
            videoPlayer = null;
        }
    }

    @Override
    public void handleInput(Vector3 mouseWorldPos) {
        if (transitioned || elapsedTime < SKIP_INPUT_GUARD_SECONDS || Gdx.input == null) {
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)
                || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)
                || Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
                || Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            transitionToGameplay();
        }
    }

    @Override
    public void update(float delta) {
        if (transitioned) {
            return;
        }
        elapsedTime += delta;
        if (videoPlayer == null || videoCompleted) {
            transitionToGameplay();
            return;
        }
        videoPlayer.update();
        if (videoCompleted) {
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
        shapeRenderer.setColor(0f, 0f, 0f, 1f);
        shapeRenderer.rect(0f, 0f, GameManager.WORLD_WIDTH, GameManager.WORLD_HEIGHT);
    }

    @Override
    public void renderUiSprites(SpriteBatch spriteBatch, BitmapFont font, GlyphLayout glyphLayout) {
        if (videoPlayer != null) {
            Texture frame = videoPlayer.getTexture();
            if (frame != null) {
                spriteBatch.setColor(Color.WHITE);
                spriteBatch.draw(frame, 0f, 0f, GameManager.WORLD_WIDTH, GameManager.WORLD_HEIGHT);
            }
        }

        if (elapsedTime >= SKIP_INPUT_GUARD_SECONDS && font != null && glyphLayout != null) {
            font.getData().setScale(1.0f);
            font.setColor(1f, 1f, 1f, 0.72f);
            String skipHint = "PRESS [SPACE] OR [ESC] TO SKIP";
            glyphLayout.setText(font, skipHint);
            float x = GameManager.WORLD_WIDTH - glyphLayout.width - 28f;
            float y = 34f;
            font.draw(spriteBatch, skipHint, x, y);
        }
    }

    @Override
    public void exit() {
        disposeVideoPlayer();
    }
}
