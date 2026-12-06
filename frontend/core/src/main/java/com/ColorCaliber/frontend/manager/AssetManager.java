package com.ColorCaliber.frontend.manager;

import com.ColorCaliber.frontend.entity.BulletStyle;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;
import com.badlogic.gdx.utils.Disposable;

import java.util.HashMap;
import java.util.Map;

/**
 * Singleton + Flyweight manager for shared HUD sprite regions and pixel-art FreeType fonts.
 *
 * <p>Exact sprite sheet regions verified from {@code All.png} (912x304) and {@code 06.png} (336x64):
 * <ul>
 *   <li>Hearts ({@code All.png}): 12x12 each at y=114, x={82 (empty), 98 (half), 114 (full)}</li>
 *   <li>Blue Diamond ({@code All.png}): 14x26 at x=305, y=4</li>
 *   <li>Dodge Bar Frame ({@code 06.png}): 48x11 at x=0, y=3 (inner slot offset +3, +3, size 42x5)</li>
 *   <li>Dodge Bar Fills ({@code 06.png}): 42x5 at x={51 (100%), 99 (80%), 147 (60%), 195 (40%), 243 (20%), 291 (10%)},
 *       rows y={6 (red), 22 (yellow), 38 (cyan), 54 (green)}</li>
 * </ul>
 */
public class AssetManager implements Disposable {

    public static final String CALIBER_CYAN = "cyan";
    public static final String CALIBER_GREEN = "green";
    public static final String CALIBER_RED = "red";
    public static final String CALIBER_YELLOW = "yellow";
    public static final String CALIBER_MAGENTA = "magenta";

    // Exact pixel coordinates in All.png (912x304)
    public static final int HEART_EMPTY_X = 82;
    public static final int HEART_HALF_X = 98;
    public static final int HEART_FULL_X = 114;
    public static final int HEART_Y = 114;
    public static final int HEART_W = 12;
    public static final int HEART_H = 12;

    public static final int DIAMOND_X = 305;
    public static final int DIAMOND_Y = 4;
    public static final int DIAMOND_W = 14;
    public static final int DIAMOND_H = 26;

    // Exact pixel coordinates in 06.png (336x64)
    public static final int BAR_FRAME_X = 0;
    public static final int BAR_FRAME_Y = 3;
    public static final int BAR_FRAME_W = 48;
    public static final int BAR_FRAME_H = 11;
    public static final int BAR_INNER_OFFSET_X = 3;
    public static final int BAR_INNER_OFFSET_Y = 3;
    public static final int BAR_FILL_W = 42;
    public static final int BAR_FILL_H = 5;

    // 06.png columns are Full (leftmost) -> Empty (rightmost).
    // Mapped here to [0 = empty, 1 = 25%, 2 = 50%, 3 = 75%, 4 = full].
    private static final int[] BAR_STATE_SOURCE_XS = new int[] { -1, 243, 147, 99, 51 };

    private static final String[] COLOR_KEYS = new String[] {
        CALIBER_CYAN, CALIBER_GREEN, CALIBER_RED, CALIBER_YELLOW, CALIBER_MAGENTA
    };
    private static final int[] COLOR_SOURCE_YS = new int[] {
        38, // cyan
        54, // green
        6,  // red
        22, // yellow
        6   // magenta (recolored from red row)
    };

    private static AssetManager instance;

    private Texture allUiTexture;
    private Texture dodgeBarAtlasTexture;
    private Texture bulletPart3ATexture;
    private Texture bulletPart3BTexture;
    private Texture bulletPart3CTexture;
    private Texture bulletPart4ATexture;
    private Texture whitePixelTexture;
    private TextureRegion[] heartRegions;
    private TextureRegion blueDiamondRegion;
    private TextureRegion whitePixelRegion;
    private final Map<String, TextureRegion[]> dodgeBarsByColor = new HashMap<String, TextureRegion[]>();
    private final Map<BulletStyle, TextureRegion> bulletRegions = new HashMap<BulletStyle, TextureRegion>();

    private static final int BULLET_TILE_SIZE = 24;

    private BitmapFont hudSmallFont;
    private BitmapFont hudCounterFont;
    private BitmapFont hudTitleFont;
    private BitmapFont hudBannerSubFont;

    private boolean loaded = false;

    private AssetManager() {
    }

    public static synchronized AssetManager getInstance() {
        if (instance == null) {
            instance = new AssetManager();
        }
        return instance;
    }

    public synchronized void ensureLoaded() {
        if (loaded) {
            return;
        }
        loadUiTextures();
        loadBulletTextures();
        loadWhitePixel();
        loadFonts();
        loaded = true;
    }

    private void loadWhitePixel() {
        Pixmap px = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        px.setColor(Color.WHITE);
        px.fill();
        whitePixelTexture = new Texture(px);
        whitePixelTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        whitePixelRegion = new TextureRegion(whitePixelTexture);
        px.dispose();
    }

    /**
     * Loads and slices shared 24x24 Flyweight bullet TextureRegions with Nearest filtering:
     * - Part 3A / 3B: Player guns (distinct color per weapon: Cyan Gun, Green SMG, Gold/Orange Shotgun)
     * - Part 4A: Enemy bullets only (distinct orb/ring/star per enemy tier & Boss)
     */
    private void loadBulletTextures() {
        if (Gdx.files == null) {
            return;
        }
        bulletRegions.clear();

        FileHandle part3A = Gdx.files.internal("Bullet 24x24 Free Part 3A.png");
        if (part3A.exists()) {
            bulletPart3ATexture = new Texture(part3A);
            bulletPart3ATexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            // Shotgun: Gold/Orange chunky jagged shard (row 2, col 8)
            bulletRegions.put(BulletStyle.PLAYER_SHOTGUN, sliceBulletTile(bulletPart3ATexture, 8, 2));
        }

        FileHandle part3B = Gdx.files.internal("Bullet 24x24 Free Part 3B.png");
        if (part3B.exists()) {
            bulletPart3BTexture = new Texture(part3B);
            bulletPart3BTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            // Straight Blaster (Gun): Cyan glowing neon bolt/orb (row 0, col 16)
            bulletRegions.put(BulletStyle.PLAYER_GUN, sliceBulletTile(bulletPart3BTexture, 16, 0));
            // Rapid SMG: Neon Green narrow rapid-fire dart/needle (row 8, col 0)
            bulletRegions.put(BulletStyle.PLAYER_SMG, sliceBulletTile(bulletPart3BTexture, 0, 8));
        }

        FileHandle part3C = Gdx.files.internal("Bullet 24x24 Free Part 3C.png");
        if (part3C.exists()) {
            bulletPart3CTexture = new Texture(part3C);
            bulletPart3CTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            // Farrel Yanuar Pet: Unique Lavender/Violet plasma bolt (row 2, col 8)
            bulletRegions.put(BulletStyle.PET_FARREL, sliceBulletTile(bulletPart3CTexture, 8, 2));
        }

        FileHandle part4A = Gdx.files.internal("Bullet 24x24 Free Part 4A.png");
        if (part4A.exists()) {
            bulletPart4ATexture = new Texture(part4A);
            bulletPart4ATexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            // Enemy 1 (Basic): Small crisp crimson/red energy ring/orb (row 5, col 0)
            bulletRegions.put(BulletStyle.ENEMY_BASIC, sliceBulletTile(bulletPart4ATexture, 0, 5));
            // Enemy 2 (Xtal): Purple swirling energy core (row 12, col 0)
            bulletRegions.put(BulletStyle.ENEMY_TYPE_2, sliceBulletTile(bulletPart4ATexture, 0, 12));
            // Enemy 3: Medium hollow-core fiery orange ring (row 0, col 16)
            bulletRegions.put(BulletStyle.ENEMY_TYPE_3, sliceBulletTile(bulletPart4ATexture, 16, 0));
            // Enemy 4 (Omnidroid Miniboss): Heavy fiery armored plasma star (row 1, col 8)
            bulletRegions.put(BulletStyle.ENEMY_MINIBOSS, sliceBulletTile(bulletPart4ATexture, 8, 1));
            // Boss Primary: Large menacing magenta/purple plasma star (row 11, col 8)
            bulletRegions.put(BulletStyle.ENEMY_BOSS, sliceBulletTile(bulletPart4ATexture, 8, 11));
            // Boss Secondary: Large crimson/gold swirling orb (row 4, col 0)
            bulletRegions.put(BulletStyle.ENEMY_BOSS_ORB, sliceBulletTile(bulletPart4ATexture, 0, 4));
        }
    }

    private static TextureRegion sliceBulletTile(Texture sheet, int col, int row) {
        return new TextureRegion(
            sheet,
            col * BULLET_TILE_SIZE,
            row * BULLET_TILE_SIZE,
            BULLET_TILE_SIZE,
            BULLET_TILE_SIZE
        );
    }

    private void loadUiTextures() {
        if (Gdx.files == null) {
            return;
        }

        FileHandle allFile = Gdx.files.internal("All.png");
        if (allFile.exists()) {
            allUiTexture = new Texture(allFile);
            allUiTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);

            heartRegions = new TextureRegion[] {
                new TextureRegion(allUiTexture, HEART_EMPTY_X, HEART_Y, HEART_W, HEART_H),
                new TextureRegion(allUiTexture, HEART_HALF_X, HEART_Y, HEART_W, HEART_H),
                new TextureRegion(allUiTexture, HEART_FULL_X, HEART_Y, HEART_W, HEART_H)
            };

            blueDiamondRegion = new TextureRegion(allUiTexture, DIAMOND_X, DIAMOND_Y, DIAMOND_W, DIAMOND_H);
        }

        FileHandle barFile = Gdx.files.internal("06.png");
        if (barFile.exists()) {
            buildComposedDodgeBars(barFile, 0, 0);
        } else if (allFile.exists()) {
            buildComposedDodgeBars(allFile, 576, 0);
        }
    }

    private void buildComposedDodgeBars(FileHandle sourceFile, int sourceOffsetX, int sourceOffsetY) {
        Pixmap srcPixmap = new Pixmap(sourceFile);
        int states = BAR_STATE_SOURCE_XS.length;
        int colors = COLOR_KEYS.length;
        Pixmap atlasPixmap = new Pixmap(BAR_FRAME_W * states, BAR_FRAME_H * colors, Pixmap.Format.RGBA8888);

        // Extract dark inner track color from the rightmost unfilled area of the cyan row
        int trackDarkColor = Color.rgba8888(0.11f, 0.12f, 0.16f, 1f);
        int fullBarMaskX = sourceOffsetX + 51;
        int fullBarMaskY = sourceOffsetY + 38;

        for (int colorIdx = 0; colorIdx < colors; colorIdx++) {
            String colorKey = COLOR_KEYS[colorIdx];
            int srcRowY = sourceOffsetY + COLOR_SOURCE_YS[colorIdx];
            boolean recolorMagenta = CALIBER_MAGENTA.equals(colorKey);
            int dstY = colorIdx * BAR_FRAME_H;

            for (int stateIdx = 0; stateIdx < states; stateIdx++) {
                int dstX = stateIdx * BAR_FRAME_W;

                // 1. Copy the 48x11 outer silver frame
                atlasPixmap.drawPixmap(
                    srcPixmap,
                    dstX, dstY,
                    sourceOffsetX + BAR_FRAME_X, sourceOffsetY + BAR_FRAME_Y,
                    BAR_FRAME_W, BAR_FRAME_H
                );

                // 2. Fill the slanted 42x5 interior track cleanly so index 0 is completely empty & dark
                for (int py = 0; py < BAR_FILL_H; py++) {
                    for (int px = 0; px < BAR_FILL_W; px++) {
                        int maskPixel = srcPixmap.getPixel(fullBarMaskX + px, fullBarMaskY + py);
                        if ((maskPixel & 0xFF) > 10) {
                            atlasPixmap.drawPixel(
                                dstX + BAR_INNER_OFFSET_X + px,
                                dstY + BAR_INNER_OFFSET_Y + py,
                                trackDarkColor
                            );
                        }
                    }
                }

                // 3. Overlay the slanted segmented fill bar for states 1..4
                int srcFillX = BAR_STATE_SOURCE_XS[stateIdx];
                if (srcFillX >= 0) {
                    for (int py = 0; py < BAR_FILL_H; py++) {
                        for (int px = 0; px < BAR_FILL_W; px++) {
                            int pixel = srcPixmap.getPixel(sourceOffsetX + srcFillX + px, srcRowY + py);
                            int alpha = pixel & 0xFF;
                            if (alpha > 10) {
                                if (recolorMagenta) {
                                    pixel = recolorRedToMagenta(pixel);
                                }
                                atlasPixmap.drawPixel(
                                    dstX + BAR_INNER_OFFSET_X + px,
                                    dstY + BAR_INNER_OFFSET_Y + py,
                                    pixel
                                );
                            }
                        }
                    }
                }
            }
        }

        dodgeBarAtlasTexture = new Texture(atlasPixmap);
        dodgeBarAtlasTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);

        for (int colorIdx = 0; colorIdx < colors; colorIdx++) {
            TextureRegion[] frames = new TextureRegion[states];
            int regionY = colorIdx * BAR_FRAME_H;
            for (int stateIdx = 0; stateIdx < states; stateIdx++) {
                frames[stateIdx] = new TextureRegion(
                    dodgeBarAtlasTexture,
                    stateIdx * BAR_FRAME_W,
                    regionY,
                    BAR_FRAME_W,
                    BAR_FRAME_H
                );
            }
            dodgeBarsByColor.put(COLOR_KEYS[colorIdx], frames);
        }

        atlasPixmap.dispose();
        srcPixmap.dispose();
    }

    private static int recolorRedToMagenta(int rgba8888) {
        int r = (rgba8888 >>> 24) & 0xFF;
        int g = (rgba8888 >>> 16) & 0xFF;
        int b = (rgba8888 >>> 8) & 0xFF;
        int a = rgba8888 & 0xFF;
        // Keep dark unfilled track pixels neutral, shift red highlights to neon magenta
        if (r > g + 35 && r > b + 35) {
            int newB = Math.min(255, (int) (r * 0.92f));
            int newG = Math.min(255, Math.max(g, (int) (r * 0.24f)));
            return (r << 24) | (newG << 16) | (newB << 8) | a;
        }
        return rgba8888;
    }

    private void loadFonts() {
        FileHandle fontFile = resolveFontFile();
        if (fontFile == null) {
            hudSmallFont = createFallbackFont(1.0f);
            hudCounterFont = createFallbackFont(1.25f);
            hudTitleFont = createFallbackFont(2.4f);
            hudBannerSubFont = createFallbackFont(1.3f);
            return;
        }

        FreeTypeFontGenerator generator = null;
        try {
            generator = new FreeTypeFontGenerator(fontFile);
            hudSmallFont = generatePixelFont(generator, 14);
            hudCounterFont = generatePixelFont(generator, 18);
            hudTitleFont = generatePixelFont(generator, 34);
            hudBannerSubFont = generatePixelFont(generator, 18);
        } catch (Exception e) {
            if (Gdx.app != null) {
                Gdx.app.error("AssetManager", "Failed generating FreeType fonts: " + e.getMessage());
            }
            hudSmallFont = createFallbackFont(1.0f);
            hudCounterFont = createFallbackFont(1.25f);
            hudTitleFont = createFallbackFont(2.4f);
            hudBannerSubFont = createFallbackFont(1.3f);
        } finally {
            if (generator != null) {
                generator.dispose();
            }
        }
    }

    private FileHandle resolveFontFile() {
        if (Gdx.files == null) {
            return null;
        }
        String[] candidates = new String[] {
            "PixeloidSans-Bold.ttf",
            "PixeloidSans-Bold.otf",
            "PixeloidSans-Bold (1).otf"
        };
        for (String path : candidates) {
            FileHandle fh = Gdx.files.internal(path);
            if (fh.exists()) {
                return fh;
            }
        }
        return null;
    }

    private static BitmapFont generatePixelFont(FreeTypeFontGenerator generator, int size) {
        FreeTypeFontParameter param = new FreeTypeFontParameter();
        param.size = size;
        param.color = Color.WHITE;
        param.minFilter = Texture.TextureFilter.Nearest;
        param.magFilter = Texture.TextureFilter.Nearest;
        param.shadowOffsetX = 2;
        param.shadowOffsetY = 2;
        param.shadowColor = new Color(0f, 0f, 0f, 0.85f);
        param.mono = false;
        return generator.generateFont(param);
    }

    private static BitmapFont createFallbackFont(float scale) {
        BitmapFont font = new BitmapFont();
        font.getData().setScale(scale);
        return font;
    }

    public TextureRegion[] getHeartRegions() {
        ensureLoaded();
        return heartRegions;
    }

    public TextureRegion getBlueDiamondRegion() {
        ensureLoaded();
        return blueDiamondRegion;
    }

    public TextureRegion getWhitePixelRegion() {
        ensureLoaded();
        return whitePixelRegion;
    }

    public TextureRegion[] getDodgeBarRegions(String caliberColorKey) {
        ensureLoaded();
        if (caliberColorKey != null) {
            TextureRegion[] found = dodgeBarsByColor.get(caliberColorKey.toLowerCase());
            if (found != null) {
                return found;
            }
        }
        return dodgeBarsByColor.get(CALIBER_CYAN);
    }

    public TextureRegion getBulletRegion(BulletStyle style) {
        ensureLoaded();
        if (style == null) {
            return null;
        }
        return bulletRegions.get(style);
    }

    public BitmapFont getHudSmallFont() {
        ensureLoaded();
        return hudSmallFont;
    }

    public BitmapFont getHudCounterFont() {
        ensureLoaded();
        return hudCounterFont;
    }

    public BitmapFont getHudTitleFont() {
        ensureLoaded();
        return hudTitleFont;
    }

    public BitmapFont getHudBannerSubFont() {
        ensureLoaded();
        return hudBannerSubFont;
    }

    @Override
    public synchronized void dispose() {
        if (allUiTexture != null) {
            allUiTexture.dispose();
            allUiTexture = null;
        }
        if (dodgeBarAtlasTexture != null) {
            dodgeBarAtlasTexture.dispose();
            dodgeBarAtlasTexture = null;
        }
        if (bulletPart3ATexture != null) {
            bulletPart3ATexture.dispose();
            bulletPart3ATexture = null;
        }
        if (bulletPart3BTexture != null) {
            bulletPart3BTexture.dispose();
            bulletPart3BTexture = null;
        }
        if (bulletPart3CTexture != null) {
            bulletPart3CTexture.dispose();
            bulletPart3CTexture = null;
        }
        if (bulletPart4ATexture != null) {
            bulletPart4ATexture.dispose();
            bulletPart4ATexture = null;
        }
        if (whitePixelTexture != null) {
            whitePixelTexture.dispose();
            whitePixelTexture = null;
        }
        bulletRegions.clear();
        heartRegions = null;
        blueDiamondRegion = null;
        whitePixelRegion = null;
        dodgeBarsByColor.clear();

        if (hudSmallFont != null) {
            hudSmallFont.dispose();
            hudSmallFont = null;
        }
        if (hudCounterFont != null) {
            hudCounterFont.dispose();
            hudCounterFont = null;
        }
        if (hudTitleFont != null) {
            hudTitleFont.dispose();
            hudTitleFont = null;
        }
        if (hudBannerSubFont != null) {
            hudBannerSubFont.dispose();
            hudBannerSubFont = null;
        }
        loaded = false;
    }
}
