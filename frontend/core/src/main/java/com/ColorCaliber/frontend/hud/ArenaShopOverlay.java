package com.ColorCaliber.frontend.hud;

import com.ColorCaliber.frontend.manager.AssetManager;
import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.manager.GameManager;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;

/**
 * Facade overlay displayed at the end of Round 2 (25-diamond weapon upgrades)
 * and Round 4 (40-diamond DoT "UPGRADE" card for both SMG and Shotgun).
 * Locks standard controls while open and resumes pacing cleanly on dismiss.
 */
public class ArenaShopOverlay {

    private final GlyphLayout layout = new GlyphLayout();
    private final Rectangle shotgunCard = new Rectangle();
    private final Rectangle smgCard = new Rectangle();
    private final Rectangle dotUpgradeCard = new Rectangle();
    private final Rectangle continueBtn = new Rectangle();

    private boolean open;
    private int afterRoundNumber;
    private Runnable onCloseCallback;
    private String feedbackMessage;
    private float feedbackTimer;
    private float openGuardTimer;

    public void open(int afterRoundNumber, Runnable onCloseCallback) {
        this.open = true;
        this.afterRoundNumber = afterRoundNumber;
        this.onCloseCallback = onCloseCallback;
        this.feedbackMessage = null;
        this.feedbackTimer = 0f;
        this.openGuardTimer = 0.25f;
        layoutCards();
    }

    public void close() {
        if (!open) {
            return;
        }
        this.open = false;
        Runnable cb = this.onCloseCallback;
        this.onCloseCallback = null;
        if (cb != null) {
            cb.run();
        }
    }

    public boolean isOpen() {
        return open;
    }

    public boolean showsDotUpgrade() {
        return afterRoundNumber >= 4;
    }

    private void layoutCards() {
        float cardY = 230f;
        float cardH = 240f;
        if (showsDotUpgrade()) {
            float cardW = 285f;
            float gap = 24f;
            float totalW = cardW * 3f + gap * 2f;
            float startX = (GameManager.WORLD_WIDTH - totalW) * 0.5f;
            shotgunCard.set(startX, cardY, cardW, cardH);
            smgCard.set(startX + cardW + gap, cardY, cardW, cardH);
            dotUpgradeCard.set(startX + (cardW + gap) * 2f, cardY, cardW, cardH);
        } else {
            float cardW = 340f;
            float gap = 36f;
            float totalW = cardW * 2f + gap;
            float startX = (GameManager.WORLD_WIDTH - totalW) * 0.5f;
            shotgunCard.set(startX, cardY, cardW, cardH);
            smgCard.set(startX + cardW + gap, cardY, cardW, cardH);
            dotUpgradeCard.set(0f, 0f, 0f, 0f);
        }

        float btnW = 300f;
        float btnH = 52f;
        continueBtn.set((GameManager.WORLD_WIDTH - btnW) * 0.5f, 130f, btnW, btnH);
    }

    public void update(float delta) {
        if (!open) {
            return;
        }
        if (openGuardTimer > 0f) {
            openGuardTimer = Math.max(0f, openGuardTimer - delta);
        }
        if (feedbackTimer > 0f) {
            feedbackTimer = Math.max(0f, feedbackTimer - delta);
        }
    }

    public void handleInput(GameManager gm, float mouseUiX, float mouseUiY) {
        if (!open || openGuardTimer > 0f || Gdx.input == null) {
            return;
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1)) {
            buyShotgun(gm);
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_2)) {
            buySmg(gm);
            return;
        }
        if (showsDotUpgrade() && Gdx.input.isKeyJustPressed(Input.Keys.NUM_3)) {
            buyDotUpgrade(gm);
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
                || Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)
                || Gdx.input.isKeyJustPressed(Input.Keys.BACKSPACE)) {
            AudioManager.getInstance().playBluePointCollectSound();
            close();
            return;
        }

        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            if (shotgunCard.contains(mouseUiX, mouseUiY)) {
                buyShotgun(gm);
            } else if (smgCard.contains(mouseUiX, mouseUiY)) {
                buySmg(gm);
            } else if (showsDotUpgrade() && dotUpgradeCard.contains(mouseUiX, mouseUiY)) {
                buyDotUpgrade(gm);
            } else if (continueBtn.contains(mouseUiX, mouseUiY)) {
                AudioManager.getInstance().playBluePointCollectSound();
                close();
            }
        }
    }

    private void buyShotgun(GameManager gm) {
        String result = gm.purchaseIntermissionWeapon(1);
        showFeedback(result);
    }

    private void buySmg(GameManager gm) {
        String result = gm.purchaseIntermissionWeapon(2);
        showFeedback(result);
    }

    private void buyDotUpgrade(GameManager gm) {
        String result = gm.purchaseDotUpgrade();
        showFeedback(result);
    }

    private void showFeedback(String msg) {
        this.feedbackMessage = msg;
        this.feedbackTimer = 2.4f;
    }

    public void render(SpriteBatch batch, GameManager gm) {
        if (!open) {
            return;
        }
        AssetManager assets = AssetManager.getInstance();
        TextureRegion px = assets.getWhitePixelRegion();
        BitmapFont titleFont = assets.getHudTitleFont();
        BitmapFont counterFont = assets.getHudCounterFont();
        BitmapFont smallFont = assets.getHudSmallFont();
        if (px == null || titleFont == null || counterFont == null || smallFont == null) {
            return;
        }

        float w = GameManager.WORLD_WIDTH;
        float h = GameManager.WORLD_HEIGHT;

        // Dark translucent backdrop
        batch.setColor(0.03f, 0.015f, 0.09f, 0.84f);
        batch.draw(px, 0f, 0f, w, h);

        // Centered Armory frame
        float panelW = showsDotUpgrade() ? 980f : 800f;
        float panelH = 540f;
        float panelX = (w - panelW) * 0.5f;
        float panelY = (h - panelH) * 0.5f;
        drawBox(batch, px, panelX, panelY, panelW, panelH,
            0.06f, 0.03f, 0.16f, 0.96f,
            0.08f, 0.96f, 1.0f, 0.95f, 3f);

        // Title
        String title = "THE ARMORY IS OPEN!";
        layout.setText(titleFont, title);
        titleFont.setColor(1.0f, 0.88f, 0.30f, 1f);
        titleFont.draw(batch, layout, (w - layout.width) * 0.5f, panelY + panelH - 28f);

        // Subtitle & Diamonds balance
        String sub = "DIAMONDS AVAILABLE: " + gm.getGlobalDiamonds()
            + "   |   " + (showsDotUpgrade() ? "ROUND 4 ARMORY" : "ROUND 2 INTERMISSION");
        layout.setText(counterFont, sub);
        counterFont.setColor(0.28f, 0.95f, 1.0f, 1f);
        counterFont.draw(batch, layout, (w - layout.width) * 0.5f, panelY + panelH - 78f);

        // Cards
        boolean canAffordWeapon = gm.getGlobalDiamonds() >= GameManager.SHOTGUN_COST;
        drawCard(
            batch, px, counterFont, smallFont, shotgunCard,
            "[1] SHOTGUN",
            "7 PELLETS x 150 DMG",
            "0.75s COOLDOWN",
            GameManager.SHOTGUN_COST + " DIAMONDS",
            canAffordWeapon,
            1.0f, 0.62f, 0.16f
        );

        drawCard(
            batch, px, counterFont, smallFont, smgCard,
            "[2] RAPID SMG",
            "DUAL STREAM 2 x 90 DMG",
            "HIGH-VELOCITY AUTO",
            GameManager.SMG_COST + " DIAMONDS",
            canAffordWeapon,
            0.22f, 0.98f, 0.48f
        );

        if (showsDotUpgrade()) {
            boolean owned = gm.getPlayer().isDotUpgradeOwned();
            boolean canAffordDot = !owned && gm.getGlobalDiamonds() >= GameManager.DOT_UPGRADE_COST;
            drawCard(
                batch, px, counterFont, smallFont, dotUpgradeCard,
                "[3] UPGRADE",
                "INFUSES SMG & SHOTGUN",
                "10 DPS DoT FOR 5.0s",
                owned ? "OWNED" : (GameManager.DOT_UPGRADE_COST + " DIAMONDS"),
                canAffordDot,
                1.0f, 0.22f, 0.86f
            );
        }

        // Continue Button
        drawBox(batch, px, continueBtn.x, continueBtn.y, continueBtn.width, continueBtn.height,
            0.90f, 0.14f, 0.52f, 0.92f,
            1.0f, 0.88f, 0.30f, 0.98f, 2.5f);
        String nextLabel = "CONTINUE [ENTER]";
        layout.setText(counterFont, nextLabel);
        counterFont.setColor(Color.WHITE);
        counterFont.draw(
            batch, layout,
            continueBtn.x + (continueBtn.width - layout.width) * 0.5f,
            continueBtn.y + (continueBtn.height + layout.height) * 0.5f
        );

        if (feedbackTimer > 0f && feedbackMessage != null) {
            layout.setText(smallFont, feedbackMessage);
            smallFont.setColor(1.0f, 0.90f, 0.36f, 1f);
            smallFont.draw(batch, layout, (w - layout.width) * 0.5f, continueBtn.y - 16f);
        }

        batch.setColor(Color.WHITE);
        titleFont.setColor(Color.WHITE);
        counterFont.setColor(Color.WHITE);
        smallFont.setColor(Color.WHITE);
    }

    private void drawCard(SpriteBatch batch, TextureRegion px, BitmapFont headerFont, BitmapFont bodyFont,
                          Rectangle rect, String title, String line1, String line2, String price,
                          boolean affordable, float ar, float ag, float ab) {
        float borderAlpha = affordable ? 0.98f : 0.42f;
        drawBox(batch, px, rect.x, rect.y, rect.width, rect.height,
            0.09f, 0.05f, 0.22f, 0.94f,
            ar, ag, ab, borderAlpha, 2.5f);

        layout.setText(headerFont, title);
        headerFont.setColor(ar, ag, ab, 1f);
        headerFont.draw(batch, layout, rect.x + (rect.width - layout.width) * 0.5f, rect.y + rect.height - 26f);

        layout.setText(bodyFont, line1);
        bodyFont.setColor(0.95f, 0.95f, 1f, 0.95f);
        bodyFont.draw(batch, layout, rect.x + (rect.width - layout.width) * 0.5f, rect.y + rect.height - 86f);

        layout.setText(bodyFont, line2);
        bodyFont.setColor(0.76f, 0.84f, 0.98f, 0.90f);
        bodyFont.draw(batch, layout, rect.x + (rect.width - layout.width) * 0.5f, rect.y + rect.height - 118f);

        layout.setText(headerFont, price);
        if ("OWNED".equals(price)) {
            headerFont.setColor(0.28f, 1.0f, 0.72f, 1f);
        } else if (affordable) {
            headerFont.setColor(1.0f, 0.88f, 0.30f, 1f);
        } else {
            headerFont.setColor(0.60f, 0.58f, 0.70f, 0.85f);
        }
        headerFont.draw(batch, layout, rect.x + (rect.width - layout.width) * 0.5f, rect.y + 46f);
    }

    private static void drawBox(SpriteBatch batch, TextureRegion px, float x, float y, float w, float h,
                                float bgR, float bgG, float bgB, float bgA,
                                float bdR, float bdG, float bdB, float bdA, float thick) {
        batch.setColor(bgR, bgG, bgB, bgA);
        batch.draw(px, x, y, w, h);
        batch.setColor(bdR, bdG, bdB, bdA);
        batch.draw(px, x, y, w, thick);
        batch.draw(px, x, y + h - thick, w, thick);
        batch.draw(px, x, y, thick, h);
        batch.draw(px, x + w - thick, y, thick, h);
        batch.setColor(Color.WHITE);
    }
}
