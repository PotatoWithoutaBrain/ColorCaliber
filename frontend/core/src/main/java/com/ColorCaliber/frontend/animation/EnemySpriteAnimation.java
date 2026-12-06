package com.ColorCaliber.frontend.animation;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;

import java.util.EnumMap;
import java.util.Map;

/**
 * Shared 8-directional multi-state sprite sheet animation handler for enemies and bosses.
 *
 * <p>Each sprite sheet has 16 columns organized into 80-frame bands (5 rows per band:
 * 8 directions x 10 frames per direction). Direction order within each band:
 * 0 = DOWN, 1 = DOWN_LEFT, 2 = LEFT, 3 = UP_LEFT, 4 = UP, 5 = UP_RIGHT, 6 = RIGHT, 7 = DOWN_RIGHT.
 *
 * <p>Textures and animation tables are cached per {@link SpriteProfile} so pooled enemies
 * share GPU resources without duplicating large sprite sheets.
 */
public class EnemySpriteAnimation {

    public enum AnimState {
        RUNNING,
        SHOOTING,
        ALT_SHOOTING,
        SPECIAL_ACTION,
        DEATH,
        TAUNTING,
        SECOND_PHASE
    }

    public enum Direction {
        DOWN(0),
        DOWN_LEFT(1),
        LEFT(2),
        UP_LEFT(3),
        UP(4),
        UP_RIGHT(5),
        RIGHT(6),
        DOWN_RIGHT(7);

        final int index;

        Direction(int index) {
            this.index = index;
        }
    }

    public enum SpriteProfile {
        ZIPLOCK(
            new String[] { "enemy_1_ziplock.png", "enemy_1_sprite.png", "ziplock.png" },
            0,  // Band 0 (Rows 0..4): Run
            2,  // Band 2 (Rows 10..14): Shooting
            1,  // Band 1 (Rows 5..9): Death
            3,  // Band 3 (Rows 15..19): Taunting
            -1  // No separate Second Phase
        ),
        XTAL(
            new String[] { "enemy_2_xtal.png", "xtal.png", "enemy_2_sprite.png" },
            0,  // Band 0 (Rows 0..4): Run
            1,  // Band 1 (Rows 5..9): Shooting (burst)
            3,  // Band 3 (Rows 15..19): Death
            2,  // Band 2 (Rows 10..14): Taunting / Celebration
            -1  // No separate Second Phase
        ),
        ENEMY_3(
            new String[] { "enemy_3_sprite.png", "enemy_3.png" },
            2,  // Band 2 (Rows 10..14): Run
            4,  // Band 4 (Rows 20..24): Directional Shooting (laser fire)
            3,  // Band 3 (Rows 15..19): Death
            0,  // Band 0 (Rows 0..4): Circular pose on player death
            -1  // No separate Second Phase
        ),
        OMNIDROID(
            new String[] { "enemy_4_omnidroid.png", "enemy_4_sprite.png", "omnidroid.png" },
            0,  // Band 0 (Rows 0..4): Run
            3,  // Band 3 (Rows 15..19): Shooting
            1,  // Band 1 (Rows 5..9): Death
            -1, // No separate Taunting
            2   // Band 2 (Rows 10..14): Second phase / get back up
        ),
        TUNG_TUNG_SAHUR(
            new String[] { "boss_tung_tung_sahur.png", "tung_tung_sahur.png", "boss_sprite.png" },
            0,  // Band 0 (Rows 0..4): Run (placeholder 1-band sheet)
            -1,
            -1,
            -1,
            -1
        ),
        IRON_MAN_BOSS(
            new String[] { "BOSS_sheet.png" },
            10, // 10 cols x 32 rows (8 rows per band)
            0,  // Band 0 (Rows 0..7): Flying
            1,  // Band 1 (Rows 8..15): Shooting (rapid 2-bullet)
            -1, // No separate death band
            3,  // Band 3 (Rows 24..31): Starting to fly
            3,  // Band 3: Takeoff / Phase transition
            2,  // Band 2 (Rows 16..23): Laser shooting
            -1,
            -1
        ),
        HULKBUSTER_BOSS(
            new String[] { "hulkbusterBOSS(PHASE2)_sheet.png" },
            10, // 10 cols x 32 rows (8 rows per band)
            0,  // Band 0 (Rows 0..7): Dashing flying
            1,  // Band 1 (Rows 8..15): Shooting mega beam
            -1, // Uses deathRowOverride = 30
            2,  // Band 2: Smash pose
            0,  // Band 0: Phase 2 dash
            2,  // Band 2 (Rows 16..23): Hulk smash to ground
            3,  // Band 3 (Rows 24..31): Flying roll
            30  // Row 30: Dedicated 10-frame collapse/death animation
        );

        final String[] pathCandidates;
        final int sheetCols;
        final int runBand;
        final int shootBand;
        final int deathBand;
        final int tauntBand;
        final int secondPhaseBand;
        final int altShootBand;
        final int specialBand;
        final int deathRowOverride;

        SpriteProfile(String[] pathCandidates, int runBand, int shootBand, int deathBand,
                      int tauntBand, int secondPhaseBand) {
            this(pathCandidates, 16, runBand, shootBand, deathBand, tauntBand, secondPhaseBand, -1, -1, -1);
        }

        SpriteProfile(String[] pathCandidates, int sheetCols, int runBand, int shootBand, int deathBand,
                      int tauntBand, int secondPhaseBand, int altShootBand, int specialBand, int deathRowOverride) {
            this.pathCandidates = pathCandidates;
            this.sheetCols = sheetCols;
            this.runBand = runBand;
            this.shootBand = shootBand;
            this.deathBand = deathBand;
            this.tauntBand = tauntBand;
            this.secondPhaseBand = secondPhaseBand;
            this.altShootBand = altShootBand;
            this.specialBand = specialBand;
            this.deathRowOverride = deathRowOverride;
        }
    }

    private static final int DIRECTION_COUNT = 8;
    private static final int FRAMES_PER_DIRECTION = 10;
    private static final int FRAMES_PER_BAND = DIRECTION_COUNT * FRAMES_PER_DIRECTION;

    private static final float RUN_FRAME_DURATION = 0.075f;
    private static final float SHOOT_FRAME_DURATION = 0.055f;
    private static final float DEATH_FRAME_DURATION = 0.08f;
    private static final float TAUNT_FRAME_DURATION = 0.085f;
    private static final float SECOND_PHASE_FRAME_DURATION = 0.09f;

    private static class SharedProfileResources {
        Texture texture;
        Animation<TextureRegion>[] runAnims;
        Animation<TextureRegion>[] shootAnims;
        Animation<TextureRegion>[] altShootAnims;
        Animation<TextureRegion>[] specialAnims;
        Animation<TextureRegion>[] deathAnims;
        Animation<TextureRegion>[] tauntAnims;
        Animation<TextureRegion>[] secondPhaseAnims;
        boolean loadAttempted;
        boolean loaded;
    }

    private static final Map<SpriteProfile, SharedProfileResources> SHARED_CACHE =
        new EnumMap<SpriteProfile, SharedProfileResources>(SpriteProfile.class);

    private SpriteProfile profile;
    private AnimState state = AnimState.RUNNING;
    private Direction facing = Direction.DOWN;
    private float stateTime = 0f;

    public EnemySpriteAnimation(SpriteProfile profile) {
        this.profile = profile;
        ensureLoaded(profile);
    }

    public static boolean isAvailable(SpriteProfile profile) {
        if (profile == null) {
            return false;
        }
        return ensureLoaded(profile).loaded;
    }

    private static SharedProfileResources getResources(SpriteProfile profile) {
        SharedProfileResources res = SHARED_CACHE.get(profile);
        if (res == null) {
            res = new SharedProfileResources();
            SHARED_CACHE.put(profile, res);
        }
        return res;
    }

    private static SharedProfileResources ensureLoaded(SpriteProfile profile) {
        SharedProfileResources res = getResources(profile);
        if (res.loadAttempted) {
            return res;
        }
        res.loadAttempted = true;

        if (Gdx.files == null) {
            return res;
        }

        FileHandle chosenFile = null;
        for (String candidate : profile.pathCandidates) {
            FileHandle fh = Gdx.files.internal(candidate);
            if (fh.exists()) {
                chosenFile = fh;
                break;
            }
        }
        if (chosenFile == null) {
            return res;
        }

        try {
            Texture texture = new Texture(chosenFile);
            int texW = texture.getWidth();
            int texH = texture.getHeight();
            Texture.TextureFilter filter = (texW >= 2048)
                ? Texture.TextureFilter.Linear
                : Texture.TextureFilter.Nearest;
            texture.setFilter(filter, filter);

            int cols = profile.sheetCols;
            int rowsPerBand = FRAMES_PER_BAND / cols;
            int totalRows = Math.max(rowsPerBand, Math.round((float) cols * texH / Math.max(1f, (float) texW)));
            int availableBands = totalRows / rowsPerBand;

            TextureRegion[][] grid = sliceGrid(texture, cols, totalRows);

            res.texture = texture;
            res.runAnims = maybeBuildBand(grid, cols, availableBands, profile.runBand, RUN_FRAME_DURATION, Animation.PlayMode.LOOP);
            res.shootAnims = maybeBuildBand(grid, cols, availableBands, profile.shootBand, SHOOT_FRAME_DURATION, Animation.PlayMode.NORMAL);
            res.altShootAnims = maybeBuildBand(grid, cols, availableBands, profile.altShootBand, SHOOT_FRAME_DURATION, Animation.PlayMode.NORMAL);
            res.specialAnims = maybeBuildBand(grid, cols, availableBands, profile.specialBand, SHOOT_FRAME_DURATION, Animation.PlayMode.NORMAL);
            if (profile.deathRowOverride >= 0 && profile.deathRowOverride < totalRows) {
                res.deathAnims = buildSingleRowBand(grid, cols, profile.deathRowOverride, DEATH_FRAME_DURATION, Animation.PlayMode.NORMAL);
            } else {
                res.deathAnims = maybeBuildBand(grid, cols, availableBands, profile.deathBand, DEATH_FRAME_DURATION, Animation.PlayMode.NORMAL);
            }
            res.tauntAnims = maybeBuildBand(grid, cols, availableBands, profile.tauntBand, TAUNT_FRAME_DURATION, Animation.PlayMode.LOOP);
            res.secondPhaseAnims = maybeBuildBand(grid, cols, availableBands, profile.secondPhaseBand, SECOND_PHASE_FRAME_DURATION, Animation.PlayMode.NORMAL);
            res.loaded = (res.runAnims != null);
        } catch (Exception e) {
            if (Gdx.app != null) {
                Gdx.app.error("EnemySpriteAnimation", "Failed loading " + chosenFile.path() + ": " + e.getMessage());
            }
            disposeProfile(profile);
            res = getResources(profile);
            res.loadAttempted = true;
        }
        return res;
    }

    private static TextureRegion[][] sliceGrid(Texture texture, int cols, int rows) {
        int texW = texture.getWidth();
        int texH = texture.getHeight();
        TextureRegion[][] grid = new TextureRegion[rows][cols];
        for (int r = 0; r < rows; r++) {
            int y0 = Math.round(r * (texH / (float) rows));
            int y1 = Math.round((r + 1) * (texH / (float) rows));
            int h = Math.max(1, y1 - y0);
            for (int c = 0; c < cols; c++) {
                int x0 = Math.round(c * (texW / (float) cols));
                int x1 = Math.round((c + 1) * (texW / (float) cols));
                int w = Math.max(1, x1 - x0);
                grid[r][c] = new TextureRegion(texture, x0, y0, w, h);
            }
        }
        return grid;
    }

    @SuppressWarnings("unchecked")
    private static Animation<TextureRegion>[] maybeBuildBand(
        TextureRegion[][] grid, int sheetCols, int availableBands, int bandIndex,
        float frameDuration, Animation.PlayMode playMode
    ) {
        if (bandIndex < 0 || bandIndex >= availableBands) {
            return null;
        }
        int bandStartIndex = bandIndex * FRAMES_PER_BAND;
        Animation<TextureRegion>[] anims = new Animation[DIRECTION_COUNT];
        for (int dir = 0; dir < DIRECTION_COUNT; dir++) {
            TextureRegion[] frames = new TextureRegion[FRAMES_PER_DIRECTION];
            int dirStart = bandStartIndex + dir * FRAMES_PER_DIRECTION;
            for (int f = 0; f < FRAMES_PER_DIRECTION; f++) {
                int linearIdx = dirStart + f;
                int row = linearIdx / sheetCols;
                int col = linearIdx % sheetCols;
                frames[f] = grid[row][col];
            }
            Animation<TextureRegion> anim = new Animation<TextureRegion>(frameDuration, frames);
            anim.setPlayMode(playMode);
            anims[dir] = anim;
        }
        return anims;
    }

    @SuppressWarnings("unchecked")
    private static Animation<TextureRegion>[] buildSingleRowBand(
        TextureRegion[][] grid, int sheetCols, int rowIndex,
        float frameDuration, Animation.PlayMode playMode
    ) {
        int count = Math.min(FRAMES_PER_DIRECTION, sheetCols);
        TextureRegion[] frames = new TextureRegion[count];
        for (int f = 0; f < count; f++) {
            frames[f] = grid[rowIndex][f];
        }
        Animation<TextureRegion> anim = new Animation<TextureRegion>(frameDuration, frames);
        anim.setPlayMode(playMode);
        Animation<TextureRegion>[] anims = new Animation[DIRECTION_COUNT];
        for (int dir = 0; dir < DIRECTION_COUNT; dir++) {
            anims[dir] = anim;
        }
        return anims;
    }

    public static void disposeProfile(SpriteProfile profile) {
        SharedProfileResources res = SHARED_CACHE.get(profile);
        if (res == null) {
            return;
        }
        if (res.texture != null) {
            res.texture.dispose();
            res.texture = null;
        }
        res.runAnims = null;
        res.shootAnims = null;
        res.altShootAnims = null;
        res.specialAnims = null;
        res.deathAnims = null;
        res.tauntAnims = null;
        res.secondPhaseAnims = null;
        res.loaded = false;
        res.loadAttempted = false;
    }

    public static void disposeAllSharedResources() {
        for (SpriteProfile p : SpriteProfile.values()) {
            disposeProfile(p);
        }
    }

    public void setProfile(SpriteProfile profile) {
        this.profile = profile;
        ensureLoaded(profile);
        reset();
    }

    public SpriteProfile getProfile() {
        return profile;
    }

    public void reset() {
        this.state = AnimState.RUNNING;
        this.facing = Direction.DOWN;
        this.stateTime = 0f;
    }

    public void update(float delta) {
        stateTime += delta;
    }

    public void setFacing(Direction facing) {
        if (facing != null) {
            this.facing = facing;
        }
    }

    public void setFacingFromVector(float dx, float dy) {
        if (Math.abs(dx) < 0.001f && Math.abs(dy) < 0.001f) {
            return;
        }
        float angle = MathUtils.atan2(dy, dx) * MathUtils.radiansToDegrees;
        if (angle < 0f) {
            angle += 360f;
        }

        if (angle >= 22.5f && angle < 67.5f) {
            facing = Direction.UP_RIGHT;
        } else if (angle >= 67.5f && angle < 112.5f) {
            facing = Direction.UP;
        } else if (angle >= 112.5f && angle < 157.5f) {
            facing = Direction.UP_LEFT;
        } else if (angle >= 157.5f && angle < 202.5f) {
            facing = Direction.LEFT;
        } else if (angle >= 202.5f && angle < 247.5f) {
            facing = Direction.DOWN_LEFT;
        } else if (angle >= 247.5f && angle < 292.5f) {
            facing = Direction.DOWN;
        } else if (angle >= 292.5f && angle < 337.5f) {
            facing = Direction.DOWN_RIGHT;
        } else {
            facing = Direction.RIGHT;
        }
    }

    public void playState(AnimState newState) {
        this.state = newState;
        this.stateTime = 0f;
    }

    public AnimState getState() {
        return state;
    }

    public boolean hasDedicatedState(AnimState queryState) {
        SharedProfileResources res = ensureLoaded(profile);
        if (!res.loaded) {
            return false;
        }
        switch (queryState) {
            case SHOOTING:
                return res.shootAnims != null;
            case ALT_SHOOTING:
                return res.altShootAnims != null;
            case SPECIAL_ACTION:
                return res.specialAnims != null;
            case DEATH:
                return res.deathAnims != null;
            case TAUNTING:
                return res.tauntAnims != null;
            case SECOND_PHASE:
                return res.secondPhaseAnims != null;
            case RUNNING:
            default:
                return res.runAnims != null;
        }
    }

    public int getCurrentFrameIndex() {
        Animation<TextureRegion> anim = getActiveAnimation();
        if (anim == null) {
            return 0;
        }
        return anim.getKeyFrameIndex(stateTime);
    }

    public boolean isCurrentAnimationFinished() {
        if (!hasDedicatedState(state)) {
            return stateTime >= 0.45f;
        }
        Animation<TextureRegion> anim = getActiveAnimation();
        if (anim == null) {
            return true;
        }
        return anim.isAnimationFinished(stateTime);
    }

    public float getCurrentAnimationProgress() {
        if (!hasDedicatedState(state)) {
            return MathUtils.clamp(stateTime / 0.45f, 0f, 1f);
        }
        Animation<TextureRegion> anim = getActiveAnimation();
        if (anim == null || anim.getAnimationDuration() <= 0f) {
            return 1f;
        }
        return MathUtils.clamp(stateTime / anim.getAnimationDuration(), 0f, 1f);
    }

    private Animation<TextureRegion> getActiveAnimation() {
        SharedProfileResources res = ensureLoaded(profile);
        if (!res.loaded) {
            return null;
        }
        int dirIdx = facing.index;
        Animation<TextureRegion>[] chosen = null;
        switch (state) {
            case SHOOTING:
                chosen = res.shootAnims;
                break;
            case ALT_SHOOTING:
                chosen = res.altShootAnims;
                break;
            case SPECIAL_ACTION:
                chosen = res.specialAnims;
                break;
            case DEATH:
                chosen = res.deathAnims;
                break;
            case TAUNTING:
                chosen = res.tauntAnims;
                break;
            case SECOND_PHASE:
                chosen = res.secondPhaseAnims;
                break;
            case RUNNING:
            default:
                chosen = res.runAnims;
                break;
        }
        if (chosen == null) {
            chosen = res.runAnims;
        }
        return chosen != null ? chosen[dirIdx] : null;
    }

    public TextureRegion getCurrentFrame() {
        Animation<TextureRegion> anim = getActiveAnimation();
        if (anim == null) {
            return null;
        }
        boolean looping = (state == AnimState.RUNNING || state == AnimState.TAUNTING || !hasDedicatedState(state));
        return anim.getKeyFrame(stateTime, looping);
    }

    public void draw(SpriteBatch batch, float x, float y, float width, float height) {
        TextureRegion frame = getCurrentFrame();
        if (frame != null) {
            batch.draw(frame, x, y, width, height);
        }
    }
}
