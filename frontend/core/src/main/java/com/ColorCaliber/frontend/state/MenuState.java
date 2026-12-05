package com.ColorCaliber.frontend.state;

import com.ColorCaliber.frontend.OnlineMain;
import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.manager.GameManager;
import com.ColorCaliber.frontend.service.BackendService;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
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
 * Synthwave-themed Title & Login Menu matching ColorCaliber's visual style.
 * Renders directly over the game's live SynthwaveBackground without modifying existing classes.
 */
public class MenuState implements GameState {

    private static final int MAX_USERNAME_LEN = 18;

    private final GameManager gameManager;
    private final OnlineMain onlineMain;
    private final BackendService backendService;

    private final StringBuilder usernameBuffer = new StringBuilder();
    private final List<BackendService.LeaderboardEntry> leaderboard = new ArrayList<BackendService.LeaderboardEntry>();

    private boolean fastestTab = true;
    private boolean connecting = false;
    private String statusText = "Enter username & press [ENTER] to start";
    private String leaderboardStatus = "Loading leaderboard...";
    private float cursorBlinkTimer = 0f;

    private final InputAdapter typingProcessor = new InputAdapter() {
        @Override
        public boolean keyTyped(char character) {
            if (connecting) return false;
            if (character == '\b') {
                if (usernameBuffer.length() > 0) {
                    usernameBuffer.deleteCharAt(usernameBuffer.length() - 1);
                }
                return true;
            }
            if (character >= 32 && character <= 126 && usernameBuffer.length() < MAX_USERNAME_LEN) {
                if (Character.isLetterOrDigit(character) || character == '_' || character == '-' || character == ' ') {
                    usernameBuffer.append(character);
                    return true;
                }
            }
            return false;
        }
    };

    public MenuState(GameManager gameManager, OnlineMain onlineMain, BackendService backendService) {
        this.gameManager = gameManager;
        this.onlineMain = onlineMain;
        this.backendService = backendService;

        String existing = onlineMain.getCurrentUsername();
        if (existing != null && !existing.trim().isEmpty()) {
            usernameBuffer.append(existing.trim());
        }
    }

    @Override
    public void enter() {
        AudioManager.getInstance().stopMusic();
        Gdx.input.setInputProcessor(typingProcessor);
        refreshLeaderboard();
    }

    private void refreshLeaderboard() {
        leaderboardStatus = "Syncing with backend...";
        backendService.fetchLeaderboard(fastestTab, new BackendService.LeaderboardCallback() {
            @Override
            public void onSuccess(List<BackendService.LeaderboardEntry> entries) {
                leaderboard.clear();
                leaderboard.addAll(entries);
                leaderboardStatus = entries.isEmpty() ? "No runs recorded yet." : "";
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
        if (connecting) return;

        if (Gdx.input.isKeyJustPressed(Input.Keys.TAB)) {
            fastestTab = !fastestTab;
            refreshLeaderboard();
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            final String uname = usernameBuffer.toString().trim();
            if (uname.isEmpty()) {
                statusText = "Please type a username first!";
                return;
            }
            connecting = true;
            statusText = "Connecting as " + uname + "...";

            backendService.loginOrRegister(uname, new BackendService.PlayerCallback() {
                @Override
                public void onSuccess(BackendService.PlayerInfo player) {
                    connecting = false;
                    onlineMain.setActivePlayer(player.id, player.username, player.highScore, player.bestCompletionTime);
                    gameManager.getStateManager().setState(new IntroCutsceneState(gameManager));
                }

                @Override
                public void onError(String message) {
                    connecting = false;
                    onlineMain.setActivePlayer(null, uname, 0, null);
                    gameManager.getStateManager().setState(
                        new IntroCutsceneState(gameManager, "Offline Mode (" + uname + ")")
                    );
                }
            });
        }
    }

    @Override
    public void update(float delta) {
        cursorBlinkTimer += delta;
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
        // Subtle dark synthwave veil over live background
        sr.setColor(0.04f, 0.015f, 0.10f, 0.62f);
        sr.rect(0f, 0f, GameManager.WORLD_WIDTH, GameManager.WORLD_HEIGHT);

        // Left card: Player Login
        float leftX = 95f;
        float leftY = 155f;
        float leftW = 470f;
        float leftH = 345f;
        drawNeonCard(sr, leftX, leftY, leftW, leftH, 0.0f, 0.92f, 1.0f);

        // Username input box inside left card
        float boxX = leftX + 36f;
        float boxY = leftY + 170f;
        float boxW = leftW - 72f;
        float boxH = 54f;
        sr.setColor(0.05f, 0.02f, 0.14f, 0.92f);
        sr.rect(boxX, boxY, boxW, boxH);
        drawBorder(sr, boxX, boxY, boxW, boxH, 1.0f, 0.22f, 0.80f, 0.95f, 2.0f);

        // Start button bar
        float btnX = leftX + 36f;
        float btnY = leftY + 84f;
        float btnW = leftW - 72f;
        float btnH = 48f;
        sr.setColor(connecting ? 0.25f : 0.95f, connecting ? 0.18f : 0.12f, connecting ? 0.40f : 0.56f, 0.88f);
        sr.rect(btnX, btnY, btnW, btnH);
        drawBorder(sr, btnX, btnY, btnW, btnH, 1.0f, 0.86f, 0.32f, 0.95f, 2.0f);

        // Right card: Live Online Leaderboard
        float rightX = 605f;
        float rightY = 155f;
        float rightW = 580f;
        float rightH = 345f;
        drawNeonCard(sr, rightX, rightY, rightW, rightH, 1.0f, 0.20f, 0.78f);

        // Divider under leaderboard header
        sr.setColor(0.0f, 0.92f, 1.0f, 0.45f);
        sr.rect(rightX + 26f, rightY + rightH - 76f, rightW - 52f, 1.5f);
    }

    private void drawNeonCard(ShapeRenderer sr, float x, float y, float w, float h,
                              float r, float g, float b) {
        sr.setColor(0.055f, 0.020f, 0.135f, 0.84f);
        sr.rect(x, y, w, h);
        drawBorder(sr, x, y, w, h, r, g, b, 0.90f, 2.2f);
    }

    private void drawBorder(ShapeRenderer sr, float x, float y, float w, float h,
                            float r, float g, float b, float a, float thickness) {
        sr.setColor(r, g, b, a);
        sr.rectLine(x, y, x + w, y, thickness);
        sr.rectLine(x, y + h, x + w, y + h, thickness);
        sr.rectLine(x, y, x, y + h, thickness);
        sr.rectLine(x + w, y, x + w, y + h, thickness);
    }

    @Override
    public void renderUiSprites(SpriteBatch batch, BitmapFont font, GlyphLayout layout) {
        // Title
        font.getData().setScale(3.4f);
        String title = "COLOR CALIBER";
        layout.setText(font, title);
        float titleX = (GameManager.WORLD_WIDTH - layout.width) * 0.5f;
        float titleY = GameManager.WORLD_HEIGHT - 68f;
        font.setColor(1.0f, 0.15f, 0.65f, 0.85f);
        font.draw(batch, title, titleX + 3f, titleY - 3f);
        font.setColor(1.0f, 0.88f, 0.30f, 1f);
        font.draw(batch, title, titleX, titleY);

        font.getData().setScale(1.15f);
        font.setColor(0.20f, 0.95f, 1.0f, 0.95f);
        String subtitle = "SYNTHWAVE BULLET HELL  |  ONLINE LEADERBOARD";
        layout.setText(font, subtitle);
        font.draw(batch, subtitle, (GameManager.WORLD_WIDTH - layout.width) * 0.5f, titleY - 58f);

        // Left Card Content
        float leftX = 95f;
        float leftY = 155f;
        float leftW = 470f;

        font.getData().setScale(1.5f);
        font.setColor(0.20f, 0.95f, 1.0f, 1f);
        font.draw(batch, "PLAYER CALLSIGN", leftX + 36f, leftY + 305f);

        font.getData().setScale(1.05f);
        font.setColor(0.80f, 0.74f, 0.92f, 0.95f);
        font.draw(batch, "Type your username to save scores & rank:", leftX + 36f, leftY + 265f);

        // Username text + blinking cursor
        font.getData().setScale(1.55f);
        font.setColor(Color.WHITE);
        boolean showCursor = !connecting && ((int) (cursorBlinkTimer * 2.2f) % 2 == 0);
        String inputDisplay = usernameBuffer.toString() + (showCursor ? "_" : "");
        if (usernameBuffer.length() == 0 && !showCursor) {
            font.setColor(0.55f, 0.48f, 0.68f, 0.85f);
            inputDisplay = "Enter username...";
        }
        font.draw(batch, inputDisplay, leftX + 52f, leftY + 206f);

        // Start button label
        font.getData().setScale(1.35f);
        font.setColor(Color.WHITE);
        String btnText = connecting ? "CONNECTING..." : "PRESS [ENTER] TO PLAY";
        layout.setText(font, btnText);
        font.draw(batch, btnText, leftX + (leftW - layout.width) * 0.5f, leftY + 116f);

        // Status note
        font.getData().setScale(0.95f);
        font.setColor(1.0f, 0.85f, 0.35f, 0.95f);
        font.draw(batch, statusText, leftX + 36f, leftY + 48f);

        // Right Card Content: Leaderboard
        float rightX = 605f;
        float rightY = 155f;
        float rightW = 580f;
        float rightH = 345f;

        font.getData().setScale(1.45f);
        font.setColor(1.0f, 0.30f, 0.82f, 1f);
        String lbTitle = fastestTab ? "LEADERBOARD: FASTEST CLEAR" : "LEADERBOARD: TOP SCORE";
        font.draw(batch, lbTitle, rightX + 28f, rightY + rightH - 26f);

        font.getData().setScale(0.95f);
        font.setColor(0.25f, 0.95f, 1.0f, 0.9f);
        font.draw(batch, "Press [TAB] to switch mode", rightX + 28f, rightY + rightH - 54f);

        float rowY = rightY + rightH - 102f;
        if (leaderboard.isEmpty()) {
            font.getData().setScale(1.1f);
            font.setColor(0.75f, 0.70f, 0.88f, 0.9f);
            font.draw(batch, leaderboardStatus, rightX + 28f, rowY - 12f);
        } else {
            int maxRows = Math.min(6, leaderboard.size());
            font.getData().setScale(1.05f);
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

                String rowText = String.format(Locale.US, "#%d  %-14s  %6d pts  %6.2fs  [%s]",
                    i + 1,
                    trimName(e.username, 14),
                    e.score,
                    e.completionTime,
                    e.weaponCode);
                font.draw(batch, rowText, rightX + 28f, rowY - i * 36f);
            }
        }

        // Footer controls hint
        font.getData().setScale(0.95f);
        font.setColor(0.70f, 0.65f, 0.85f, 0.85f);
        String controls = "Controls: WASD Move  |  Mouse Aim & Shoot  |  SPACE Dodge Roll  |  [1]/[2] Gun Shop (Round 3+)";
        layout.setText(font, controls);
        font.draw(batch, controls, (GameManager.WORLD_WIDTH - layout.width) * 0.5f, 74f);
    }

    private static String trimName(String name, int maxLen) {
        if (name == null) return "Player";
        return name.length() <= maxLen ? name : name.substring(0, maxLen - 1) + ".";
    }

    @Override
    public void exit() {
        Gdx.input.setInputProcessor(null);
    }
}
