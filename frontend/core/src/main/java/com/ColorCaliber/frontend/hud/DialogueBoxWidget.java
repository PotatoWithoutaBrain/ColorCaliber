package com.ColorCaliber.frontend.hud;

import com.ColorCaliber.frontend.manager.AssetManager;
import com.ColorCaliber.frontend.manager.GameManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Align;

/**
 * Retrowave pixel-art dialogue & tutorial objective box docked at the bottom-center
 * of screen-space UI coordinates so camera zoom/shake never distorts it.
 */
public class DialogueBoxWidget extends HudWidget {

    private static final float BOX_WIDTH = 880f;
    private static final float BOX_HEIGHT = 148f;
    private static final float CHARS_PER_SECOND = 42f;

    private static final Color SHADOW_COLOR = new Color(0.01f, 0.01f, 0.04f, 0.72f);
    private static final Color BACKDROP_COLOR = new Color(0.04f, 0.03f, 0.11f, 0.93f);
    private static final Color HEADER_BG_COLOR = new Color(0.08f, 0.06f, 0.20f, 0.96f);
    private static final Color BORDER_CYAN = new Color(0.08f, 0.96f, 1.0f, 0.96f);
    private static final Color BORDER_MAGENTA = new Color(0.95f, 0.16f, 0.72f, 0.88f);
    private static final Color SPEAKER_GOLD = new Color(1.0f, 0.86f, 0.28f, 1f);
    private static final Color OBJECTIVE_GOLD = new Color(1.0f, 0.88f, 0.34f, 1f);
    private static final Color SKIP_HINT_COLOR = new Color(0.74f, 0.78f, 0.92f, 0.85f);

    private final GlyphLayout speakerLayout = new GlyphLayout();
    private final GlyphLayout stepLayout = new GlyphLayout();
    private final GlyphLayout bodyLayout = new GlyphLayout();
    private final GlyphLayout promptLayout = new GlyphLayout();

    private String speaker = "SYSTEM // CALIBRATION";
    private String fullMessage = "";
    private String visibleMessage = "";
    private String objectiveText = "";
    private String stepLabel = "";
    private boolean showNextPrompt = true;

    private float typeTimer = 0f;
    private int lastVisibleChars = 0;
    private float blinkTimer = 0f;

    public DialogueBoxWidget() {
        super((GameManager.WORLD_WIDTH - BOX_WIDTH) * 0.5f, 20f, BOX_WIDTH, BOX_HEIGHT);
        this.visible = false;
    }

    public void showMessage(String speaker, String message, String objectiveText,
                            String stepLabel, boolean showNextPrompt) {
        this.speaker = (speaker != null && !speaker.isEmpty()) ? speaker : "SYSTEM // CALIBRATION";
        this.fullMessage = message != null ? message : "";
        this.objectiveText = objectiveText != null ? objectiveText : "";
        this.stepLabel = stepLabel != null ? stepLabel : "";
        this.showNextPrompt = showNextPrompt;
        this.typeTimer = 0f;
        this.lastVisibleChars = 0;
        this.visibleMessage = "";
        this.blinkTimer = 0f;
        this.visible = true;
    }

    public void setObjectiveText(String objectiveText) {
        this.objectiveText = objectiveText != null ? objectiveText : "";
    }

    public void hide() {
        this.visible = false;
    }

    public boolean isTypingComplete() {
        return lastVisibleChars >= fullMessage.length();
    }

    public void finishTyping() {
        this.lastVisibleChars = fullMessage.length();
        this.visibleMessage = fullMessage;
        this.typeTimer = fullMessage.length() / CHARS_PER_SECOND;
    }

    @Override
    public void update(float delta) {
        if (!visible) {
            return;
        }
        blinkTimer += delta;
        if (lastVisibleChars < fullMessage.length()) {
            typeTimer += delta;
            int targetChars = Math.min(fullMessage.length(), (int) (typeTimer * CHARS_PER_SECOND));
            if (targetChars != lastVisibleChars) {
                lastVisibleChars = targetChars;
                visibleMessage = fullMessage.substring(0, targetChars);
            }
        }
    }

    @Override
    public void render(SpriteBatch batch) {
        if (!visible) {
            return;
        }

        AssetManager assets = AssetManager.getInstance();
        TextureRegion px = assets.getWhitePixelRegion();
        BitmapFont smallFont = assets.getHudSmallFont();

        if (px != null) {
            // Outer drop shadow
            batch.setColor(SHADOW_COLOR);
            batch.draw(px, x + 5f, y - 5f, width, height);

            // Dark navy/obsidian backdrop
            batch.setColor(BACKDROP_COLOR);
            batch.draw(px, x, y, width, height);

            // Top header bar
            float headerH = 28f;
            batch.setColor(HEADER_BG_COLOR);
            batch.draw(px, x + 4f, y + height - headerH - 4f, width - 8f, headerH);

            // Outer cyan pixel border (2px)
            drawBorder(batch, px, x, y, width, height, 2f, BORDER_CYAN);

            // Inner magenta pixel border (2px)
            drawBorder(batch, px, x + 4f, y + 4f, width - 8f, height - 8f, 2f, BORDER_MAGENTA);

            // Header divider line
            batch.setColor(BORDER_CYAN);
            batch.draw(px, x + 6f, y + height - headerH - 5f, width - 12f, 2f);
            batch.setColor(Color.WHITE);
        }

        // Speaker header tag
        String upperSpeaker = speaker.toUpperCase();
        boolean isPlayerSpeaker = upperSpeaker.contains("PLAYER")
            || upperSpeaker.contains("PROTAGONIST")
            || upperSpeaker.contains("TIAN");
        smallFont.setColor(isPlayerSpeaker ? SPEAKER_GOLD : BORDER_CYAN);
        speakerLayout.setText(smallFont, speaker);
        smallFont.draw(batch, speakerLayout, x + 18f, y + height - 11f);

        // Step label + skip hint in header right
        String rightHeader = stepLabel.isEmpty()
            ? "[ESC / TAB] SKIP TUTORIAL"
            : stepLabel + "   |   [ESC / TAB] SKIP";
        smallFont.setColor(SKIP_HINT_COLOR);
        stepLayout.setText(smallFont, rightHeader);
        smallFont.draw(batch, stepLayout, x + width - stepLayout.width - 18f, y + height - 11f);

        // Body typewriter text (wrapped inside the box)
        float textX = x + 20f;
        float textTopY = y + height - 46f;
        float wrapW = width - 40f;
        smallFont.setColor(Color.WHITE);
        bodyLayout.setText(smallFont, visibleMessage, Color.WHITE, wrapW, Align.left, true);
        smallFont.draw(batch, bodyLayout, textX, textTopY);

        // Bottom badge: Objective OR blinking Next prompt
        if (!objectiveText.isEmpty()) {
            smallFont.setColor(OBJECTIVE_GOLD);
            promptLayout.setText(smallFont, objectiveText);
            smallFont.draw(batch, promptLayout, x + 20f, y + 26f);
        }

        if (showNextPrompt) {
            boolean done = isTypingComplete();
            float blinkAlpha = done
                ? (0.55f + 0.45f * MathUtils.sin(blinkTimer * 7f))
                : 0.45f;
            String prompt = done ? "v NEXT [SPACE / CLICK]" : "[SPACE / CLICK] SKIP TEXT";
            smallFont.setColor(BORDER_CYAN.r, BORDER_CYAN.g, BORDER_CYAN.b, blinkAlpha);
            promptLayout.setText(smallFont, prompt);
            smallFont.draw(batch, promptLayout, x + width - promptLayout.width - 20f, y + 26f);
        }

        smallFont.setColor(Color.WHITE);
    }

    private static void drawBorder(SpriteBatch batch, TextureRegion px,
                                   float bx, float by, float bw, float bh,
                                   float thickness, Color color) {
        batch.setColor(color);
        batch.draw(px, bx, by, bw, thickness);
        batch.draw(px, bx, by + bh - thickness, bw, thickness);
        batch.draw(px, bx, by, thickness, bh);
        batch.draw(px, bx + bw - thickness, by, thickness, bh);
    }
}
