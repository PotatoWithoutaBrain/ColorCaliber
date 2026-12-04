package com.ColorCaliber.frontend.state;

import com.ColorCaliber.frontend.OnlineMain;
import com.ColorCaliber.frontend.manager.GameManager;
import com.ColorCaliber.frontend.service.BackendService;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Decorator state wrapping VictoryState / GameOverState to submit scores to the backend
 * and display the live Synthwave Online Leaderboard without modifying existing state classes.
 */
public class OnlineResultState implements GameState {

    private final GameManager gameManager;
    private final OnlineMain onlineMain;
    private final BackendService backendService;
    private final GameState delegate;
    private final boolean victory;

    private final List<BackendService.LeaderboardEntry> leaderboard = new ArrayList<BackendService.LeaderboardEntry>();
    private boolean fastestTab = true;
    private String syncStatus = "Saving run to cloud...";
    private String leaderboardStatus = "Loading leaderboard...";

    public OnlineResultState(GameManager gameManager,
                             OnlineMain onlineMain,
                             BackendService backendService,
                             GameState delegate,
                             boolean victory) {
        this.gameManager = gameManager;
        this.onlineMain = onlineMain;
        this.backendService = backendService;
        this.delegate = delegate;
        this.victory = victory;
    }

    @Override
    public void enter() {
        // Note: delegate.enter() was already invoked by GameManager before wrapping.
        submitRunToBackend();
    }

    private void submitRunToBackend() {
        String playerId = onlineMain.getCurrentPlayerId();
        String weaponCode = BackendService.resolveWeaponCode(gameManager.getPlayer().getWeapon());
        int weaponLevel = gameManager.getPlayer().getWeapon() != null
            ? gameManager.getPlayer().getWeapon().getLevel()
            : 1;

        if (playerId == null || playerId.trim().isEmpty()) {
            syncStatus = "Offline Mode (score not synced)";
            fetchLeaderboard();
            return;
        }

        backendService.submitScore(
            playerId,
            weaponCode,
            weaponLevel,
            gameManager.getFinalScore(),
            gameManager.getElapsedTime(),
            gameManager.getCurrentRound(),
            gameManager.getGlobalDiamonds(),
            gameManager.getBlueGridPoints(),
            victory,
            new BackendService.ScoreCallback() {
                @Override
                public void onSuccess() {
                    syncStatus = "SAVED TO CLOUD (" + onlineMain.getCurrentUsername() + ")";
                    fetchLeaderboard();
                }

                @Override
                public void onError(String message) {
                    syncStatus = "Sync failed: " + message;
                    fetchLeaderboard();
                }
            }
        );
    }

    private void fetchLeaderboard() {
        leaderboardStatus = "Loading...";
        backendService.fetchLeaderboard(fastestTab, new BackendService.LeaderboardCallback() {
            @Override
            public void onSuccess(List<BackendService.LeaderboardEntry> entries) {
                leaderboard.clear();
                leaderboard.addAll(entries);
                leaderboardStatus = entries.isEmpty() ? "No scores yet." : "";
            }

            @Override
            public void onError(String message) {
                leaderboard.clear();
                leaderboardStatus = "Offline (" + message + ")";
            }
        });
    }

    @Override
    public void handleInput(Vector3 mouseWorldPos) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            gameManager.startNewGame();
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.M)) {
            onlineMain.openMenu();
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.TAB)) {
            fastestTab = !fastestTab;
            fetchLeaderboard();
        }
    }

    @Override
    public void update(float delta) {
        delegate.update(delta);
    }

    @Override
    public void renderWorldShapes(ShapeRenderer shapeRenderer) {
        delegate.renderWorldShapes(shapeRenderer);
    }

    @Override
    public void renderWorldSprites(SpriteBatch spriteBatch) {
        delegate.renderWorldSprites(spriteBatch);
    }

    @Override
    public void renderUiShapes(ShapeRenderer sr) {
        sr.setColor(victory ? 0.02f : 0.08f, victory ? 0.05f : 0.01f, victory ? 0.10f : 0.05f, 0.56f);
        sr.rect(0f, 0f, GameManager.WORLD_WIDTH, GameManager.WORLD_HEIGHT);

        float cardW = 760f;
        float cardH = 470f;
        float cardX = (GameManager.WORLD_WIDTH - cardW) * 0.5f;
        float cardY = (GameManager.WORLD_HEIGHT - cardH) * 0.5f;

        sr.setColor(0.055f, 0.020f, 0.135f, 0.88f);
        sr.rect(cardX, cardY, cardW, cardH);

        float br = victory ? 0.12f : 1.0f;
        float bg = victory ? 0.95f : 0.20f;
        float bb = victory ? 0.82f : 0.58f;
        sr.setColor(br, bg, bb, 0.92f);
        sr.rectLine(cardX, cardY, cardX + cardW, cardY, 2.4f);
        sr.rectLine(cardX, cardY + cardH, cardX + cardW, cardY + cardH, 2.4f);
        sr.rectLine(cardX, cardY, cardX, cardY + cardH, 2.4f);
        sr.rectLine(cardX + cardW, cardY, cardX + cardW, cardY + cardH, 2.4f);

        // Divider between stats and leaderboard
        sr.setColor(1.0f, 0.22f, 0.80f, 0.55f);
        sr.rect(cardX + 36f, cardY + 286f, cardW - 72f, 1.5f);
    }

    @Override
    public void renderUiSprites(SpriteBatch batch, BitmapFont font, GlyphLayout layout) {
        float cardW = 760f;
        float cardH = 470f;
        float cardX = (GameManager.WORLD_WIDTH - cardW) * 0.5f;
        float cardY = (GameManager.WORLD_HEIGHT - cardH) * 0.5f;

        // Title
        font.getData().setScale(2.7f);
        font.setColor(victory ? new Color(0.20f, 0.98f, 0.78f, 1f) : new Color(1.0f, 0.24f, 0.42f, 1f));
        String title = victory ? "VICTORY!" : "GAME OVER";
        layout.setText(font, title);
        font.draw(batch, title, (GameManager.WORLD_WIDTH - layout.width) * 0.5f, cardY + cardH - 30f);

        // Run summary
        String weaponName = gameManager.getPlayer().getWeapon() != null
            ? gameManager.getPlayer().getWeapon().getName()
            : "Straight Blaster";

        font.getData().setScale(1.15f);
        font.setColor(Color.WHITE);
        String stats = String.format(Locale.US, "Time: %.2fs  |  Score: %d  |  Round: %d/%d  |  Weapon: %s",
            gameManager.getElapsedTime(),
            gameManager.getFinalScore(),
            gameManager.getCurrentRound(),
            GameManager.MAX_ROUNDS,
            weaponName);
        layout.setText(font, stats);
        font.draw(batch, stats, (GameManager.WORLD_WIDTH - layout.width) * 0.5f, cardY + cardH - 105f);

        // Cloud sync pill
        font.getData().setScale(1.0f);
        font.setColor(0.25f, 0.95f, 1.0f, 0.95f);
        layout.setText(font, syncStatus);
        font.draw(batch, syncStatus, (GameManager.WORLD_WIDTH - layout.width) * 0.5f, cardY + cardH - 140f);

        // Leaderboard section
        font.getData().setScale(1.25f);
        font.setColor(1.0f, 0.85f, 0.30f, 1f);
        String lbHeader = fastestTab
            ? "TOP 5 FASTEST CLEARS  ([TAB] Top Score)"
            : "TOP 5 HIGH SCORES  ([TAB] Fastest Clear)";
        font.draw(batch, lbHeader, cardX + 40f, cardY + 266f);

        float rowY = cardY + 228f;
        if (leaderboard.isEmpty()) {
            font.getData().setScale(1.05f);
            font.setColor(0.75f, 0.70f, 0.88f, 0.9f);
            font.draw(batch, leaderboardStatus, cardX + 40f, rowY);
        } else {
            font.getData().setScale(1.05f);
            int maxRows = Math.min(5, leaderboard.size());
            for (int i = 0; i < maxRows; i++) {
                BackendService.LeaderboardEntry e = leaderboard.get(i);
                if (i == 0) {
                    font.setColor(1.0f, 0.88f, 0.30f, 1f);
                } else if (i == 1) {
                    font.setColor(0.35f, 0.96f, 1.0f, 1f);
                } else if (i == 2) {
                    font.setColor(1.0f, 0.45f, 0.85f, 1f);
                } else {
                    font.setColor(0.92f, 0.90f, 0.98f, 0.92f);
                }
                String line = String.format(Locale.US, "#%d   %-16s   %6d pts   %6.2fs   [%s]",
                    i + 1,
                    trimName(e.username, 16),
                    e.score,
                    e.completionTime,
                    e.weaponCode);
                font.draw(batch, line, cardX + 44f, rowY - i * 32f);
            }
        }

        // Action prompts
        font.getData().setScale(1.2f);
        font.setColor(Color.WHITE);
        String actions = "[R] Play Again    |    [M] Main Menu";
        layout.setText(font, actions);
        font.draw(batch, actions, (GameManager.WORLD_WIDTH - layout.width) * 0.5f, cardY + 44f);
    }

    private static String trimName(String name, int maxLen) {
        if (name == null) return "Player";
        return name.length() <= maxLen ? name : name.substring(0, maxLen - 1) + ".";
    }

    @Override
    public void exit() {
        delegate.exit();
    }
}
