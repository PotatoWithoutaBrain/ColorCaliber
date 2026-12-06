package com.ColorCaliber.frontend.state;

import com.ColorCaliber.frontend.OnlineMain;
import com.ColorCaliber.frontend.manager.AssetManager;
import com.ColorCaliber.frontend.manager.GameManager;
import com.ColorCaliber.frontend.service.BackendService;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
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
        AssetManager assets = AssetManager.getInstance();
        BitmapFont titleFont = assets.getHudTitleFont();
        BitmapFont bodyFont = assets.getHudCounterFont();
        BitmapFont smallFont = assets.getHudSmallFont();
        BitmapFont promptFont = assets.getHudBannerSubFont();

        float cardW = 760f;
        float cardH = 470f;
        float cardX = (GameManager.WORLD_WIDTH - cardW) * 0.5f;
        float cardY = (GameManager.WORLD_HEIGHT - cardH) * 0.5f;

        // Title
        titleFont.setColor(victory ? new Color(0.20f, 0.98f, 0.78f, 1f) : new Color(1.0f, 0.24f, 0.42f, 1f));
        String title = victory ? "VICTORY!" : "GAME OVER";
        layout.setText(titleFont, title);
        titleFont.draw(batch, title, (GameManager.WORLD_WIDTH - layout.width) * 0.5f, cardY + cardH - 28f);
        titleFont.setColor(Color.WHITE);

        // Empty heart UI icons from All.png on Game Over
        if (!victory) {
            TextureRegion[] hearts = assets.getHeartRegions();
            if (hearts != null && hearts.length > 0 && hearts[0] != null) {
                TextureRegion emptyHeart = hearts[0];
                int heartCount = 4;
                float heartSize = 20f;
                float heartGap = 6f;
                float totalHeartsW = heartCount * heartSize + (heartCount - 1) * heartGap;
                float heartStartX = (GameManager.WORLD_WIDTH - totalHeartsW) * 0.5f;
                float heartY = cardY + cardH - 98f;
                batch.setColor(1f, 0.45f, 0.48f, 1f);
                for (int i = 0; i < heartCount; i++) {
                    batch.draw(emptyHeart, heartStartX + i * (heartSize + heartGap), heartY, heartSize, heartSize);
                }
                batch.setColor(Color.WHITE);
            }
        }

        // Run summary
        String weaponName = gameManager.getPlayer().getWeapon() != null
            ? gameManager.getPlayer().getWeapon().getName()
            : "Straight Blaster";

        smallFont.setColor(Color.WHITE);
        String stats = String.format(Locale.US, "TIME: %.1fs  |  SCORE: %d  |  ROUND: %d/%d  |  %s",
            gameManager.getElapsedTime(),
            gameManager.getFinalScore(),
            gameManager.getCurrentRound(),
            GameManager.MAX_ROUNDS,
            weaponName);
        layout.setText(smallFont, stats);
        smallFont.draw(batch, stats, (GameManager.WORLD_WIDTH - layout.width) * 0.5f, cardY + cardH - 114f);

        // Diamonds + Cloud sync status
        String diamondAndSync = gameManager.getGlobalDiamonds() + "   |   " + syncStatus;
        smallFont.setColor(0.25f, 0.95f, 1.0f, 0.95f);
        layout.setText(smallFont, diamondAndSync);
        TextureRegion diamondIcon = assets.getBlueDiamondRegion();
        float syncY = cardY + cardH - 144f;
        if (diamondIcon != null) {
            float iconW = diamondIcon.getRegionWidth() * 0.85f;
            float iconH = diamondIcon.getRegionHeight() * 0.85f;
            float totalW = iconW + 6f + layout.width;
            float startX = (GameManager.WORLD_WIDTH - totalW) * 0.5f;
            batch.setColor(Color.WHITE);
            batch.draw(diamondIcon, startX, syncY - iconH * 0.78f, iconW, iconH);
            smallFont.draw(batch, diamondAndSync, startX + iconW + 6f, syncY);
        } else {
            smallFont.draw(batch, diamondAndSync, (GameManager.WORLD_WIDTH - layout.width) * 0.5f, syncY);
        }
        smallFont.setColor(Color.WHITE);

        // Leaderboard section
        bodyFont.setColor(1.0f, 0.85f, 0.30f, 1f);
        String lbHeader = fastestTab
            ? "TOP 5 FASTEST CLEARS  ([TAB] TOP SCORE)"
            : "TOP 5 HIGH SCORES  ([TAB] FASTEST)";
        bodyFont.draw(batch, lbHeader, cardX + 40f, cardY + 266f);
        bodyFont.setColor(Color.WHITE);

        float rowY = cardY + 226f;
        if (leaderboard.isEmpty()) {
            smallFont.setColor(0.75f, 0.70f, 0.88f, 0.9f);
            smallFont.draw(batch, leaderboardStatus, cardX + 40f, rowY);
            smallFont.setColor(Color.WHITE);
        } else {
            int maxRows = Math.min(5, leaderboard.size());
            for (int i = 0; i < maxRows; i++) {
                BackendService.LeaderboardEntry e = leaderboard.get(i);
                if (i == 0) {
                    smallFont.setColor(1.0f, 0.88f, 0.30f, 1f);
                } else if (i == 1) {
                    smallFont.setColor(0.35f, 0.96f, 1.0f, 1f);
                } else if (i == 2) {
                    smallFont.setColor(1.0f, 0.45f, 0.85f, 1f);
                } else {
                    smallFont.setColor(0.92f, 0.90f, 0.98f, 0.92f);
                }
                String line = String.format(Locale.US, "#%d   %-16s   %6d PTS   %6.2fs   [%s]",
                    i + 1,
                    trimName(e.username, 16),
                    e.score,
                    e.completionTime,
                    e.weaponCode);
                smallFont.draw(batch, line, cardX + 44f, rowY - i * 32f);
            }
            smallFont.setColor(Color.WHITE);
        }

        // Action prompts
        promptFont.setColor(Color.WHITE);
        String actions = "[R] PLAY AGAIN    |    [M] MAIN MENU";
        layout.setText(promptFont, actions);
        promptFont.draw(batch, actions, (GameManager.WORLD_WIDTH - layout.width) * 0.5f, cardY + 46f);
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
