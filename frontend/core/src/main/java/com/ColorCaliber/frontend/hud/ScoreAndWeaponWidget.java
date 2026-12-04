package com.ColorCaliber.frontend.hud;

import com.ColorCaliber.frontend.manager.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/**
 * Top-left text widget displaying {@code SCORE} in warm gold and active {@code WEAPON}
 * tinted to match the current caliber color.
 */
public class ScoreAndWeaponWidget extends HudWidget {

    private static final Color GOLD_SCORE = new Color(1.0f, 0.84f, 0.28f, 1f);
    private static final Color CYAN_WEAPON = new Color(0.55f, 0.95f, 1.0f, 1f);
    private static final Color GREEN_WEAPON = new Color(0.52f, 1.0f, 0.58f, 1f);
    private static final Color RED_WEAPON = new Color(1.0f, 0.56f, 0.44f, 1f);
    private static final Color YELLOW_WEAPON = new Color(1.0f, 0.90f, 0.42f, 1f);
    private static final Color MAGENTA_WEAPON = new Color(1.0f, 0.55f, 0.96f, 1f);

    private final GlyphLayout scoreLayout = new GlyphLayout();
    private final GlyphLayout weaponLayout = new GlyphLayout();

    private long score = 0L;
    private String scoreText = "SCORE: 0";
    private String weaponText = "WEAPON: STRAIGHT BLASTER";
    private Color weaponColor = CYAN_WEAPON;

    public ScoreAndWeaponWidget(float x, float y) {
        super(x, y, 260f, 44f);
    }

    public void setScore(long score) {
        this.score = Math.max(0L, score);
        this.scoreText = "SCORE: " + this.score;
    }

    public void setWeapon(String weaponName, String caliberColorKey) {
        String name = (weaponName != null && !weaponName.isEmpty())
            ? weaponName.toUpperCase()
            : "STRAIGHT BLASTER";
        this.weaponText = "WEAPON: " + name;
        this.weaponColor = resolveWeaponColor(caliberColorKey);
    }

    private static Color resolveWeaponColor(String caliberColorKey) {
        if (caliberColorKey == null) {
            return Color.WHITE;
        }
        String key = caliberColorKey.toLowerCase();
        if (AssetManager.CALIBER_GREEN.equals(key)) return GREEN_WEAPON;
        if (AssetManager.CALIBER_RED.equals(key)) return RED_WEAPON;
        if (AssetManager.CALIBER_YELLOW.equals(key)) return YELLOW_WEAPON;
        if (AssetManager.CALIBER_MAGENTA.equals(key)) return MAGENTA_WEAPON;
        if (AssetManager.CALIBER_CYAN.equals(key)) return CYAN_WEAPON;
        return Color.WHITE;
    }

    @Override
    public void update(float delta) {
    }

    @Override
    public void render(SpriteBatch batch) {
        BitmapFont font = AssetManager.getInstance().getHudSmallFont();

        font.setColor(GOLD_SCORE);
        scoreLayout.setText(font, scoreText);
        font.draw(batch, scoreLayout, x, y);

        font.setColor(weaponColor);
        weaponLayout.setText(font, weaponText);
        font.draw(batch, weaponLayout, x, y - 22f);

        font.setColor(Color.WHITE);
    }
}
