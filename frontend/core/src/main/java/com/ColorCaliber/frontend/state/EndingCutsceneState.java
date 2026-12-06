package com.ColorCaliber.frontend.state;

import com.ColorCaliber.frontend.manager.AssetManager;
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
 * Top-level State pattern implementation played upon completing the game.
 * Plays the ending WebM cutscene (1280x720) with audio via gdx-video and returns to MainMenuState afterward.
 */
public class EndingCutsceneState implements GameState {

    private static final String DEFAULT_ENDING_PATH = "ending.webm";
    private static final float SKIP_INPUT_GUARD_SECONDS = 0.3f;

    private final GameManager gameManager;
    private final String cutscenePath;
    private final Runnable onComplete;

    private VideoPlayer videoPlayer;
    private float elapsedTime;
    private volatile boolean videoCompleted;
    private boolean transitioned;

    public EndingCutsceneState(GameManager gameManager) {
        this(gameManager, DEFAULT_ENDING_PATH, null);
    }

    public EndingCutsceneState(GameManager gameManager, String cutscenePath, Runnable onComplete) {
        this.gameManager = gameManager;
        this.cutscenePath = cutscenePath;
        this.onComplete = onComplete;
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
            returnToMainMenu();
            return;
        }

        FileHandle videoFile = Gdx.files.internal(cutscenePath);
        if (!videoFile.exists()) {
            Gdx.app.log("EndingCutsceneState", "Ending cutscene file not found (" + cutscenePath + "); returning to main menu.");
            returnToMainMenu();
            return;
        }

        try {
            videoPlayer = VideoPlayerCreator.createVideoPlayer();
            if (videoPlayer == null) {
                Gdx.app.error("EndingCutsceneState", "VideoPlayerCreator returned null; returning to main menu.");
                returnToMainMenu();
                return;
            }
            videoPlayer.setOnCompletionListener(file -> videoCompleted = true);
            boolean started = videoPlayer.play(videoFile);
            if (!started) {
                Gdx.app.error("EndingCutsceneState", "Failed to start ending cutscene playback: " + cutscenePath);
                disposeVideoPlayer();
                returnToMainMenu();
            }
        } catch (Throwable t) {
            Gdx.app.error("EndingCutsceneState", "Error playing ending cutscene: " + cutscenePath, t);
            disposeVideoPlayer();
            returnToMainMenu();
        }
    }

    private void returnToMainMenu() {
        if (transitioned) {
            return;
        }
        transitioned = true;
        if (onComplete != null) {
            onComplete.run();
        } else {
            gameManager.getStateManager().setState(new MainMenuState(gameManager));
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
            returnToMainMenu();
        }
    }

    @Override
    public void update(float delta) {
        if (transitioned) {
            return;
        }
        elapsedTime += delta;
        if (videoPlayer == null || videoCompleted) {
            returnToMainMenu();
            return;
        }
        videoPlayer.update();
        if (videoCompleted) {
            returnToMainMenu();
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

        if (elapsedTime >= SKIP_INPUT_GUARD_SECONDS && glyphLayout != null) {
            BitmapFont skipFont = AssetManager.getInstance().getHudSmallFont();
            if (skipFont == null) {
                skipFont = font;
            }
            if (skipFont != null) {
                skipFont.setColor(1f, 1f, 1f, 0.72f);
                String skipHint = "PRESS [SPACE] OR [ESC] TO SKIP";
                glyphLayout.setText(skipFont, skipHint);
                float x = GameManager.WORLD_WIDTH - glyphLayout.width - 28f;
                float y = 34f;
                skipFont.draw(spriteBatch, skipHint, x, y);
                skipFont.setColor(Color.WHITE);
            }
        }
    }

    @Override
    public void exit() {
        disposeVideoPlayer();
    }
}
