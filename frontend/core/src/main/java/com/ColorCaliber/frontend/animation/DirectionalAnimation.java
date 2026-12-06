package com.ColorCaliber.frontend.animation;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;

/**
 * Handles 8-directional character sprite sheet animations for the player.
 *
 * <p>Supports:
 * <ul>
 *   <li>{@link CharacterSkin#STAR_SOLDIER}: {@code star_soldier.png} (320x1024, 10x32 grid of 32x32 frames):
 *       Band 0 (Rows 0..7) = Run, Band 1 (Rows 8..15) = Death, Band 2 (Rows 16..23) = Shooting &amp; Ready Idle,
 *       Band 3 (Rows 24..31) = Jump/Dodging; direction order per band:
 *       0=DOWN, 1=DOWN_LEFT, 2=LEFT, 3=UP_LEFT, 4=UP, 5=UP_RIGHT, 6=RIGHT, 7=DOWN_RIGHT.</li>
 *   <li>{@link CharacterSkin#FARREL}: {@code farelsheet.png} (1024x256, 8x2 grid of 128x128 frames):
 *       Row 0 = Idle/Move, Row 1 = Shooting blast; column order clockwise from RIGHT:
 *       0=RIGHT, 1=DOWN_RIGHT, 2=DOWN, 3=DOWN_LEFT, 4=LEFT, 5=UP_LEFT, 6=UP, 7=UP_RIGHT.</li>
 *   <li>{@link CharacterSkin#LEGACY_6WAY}: {@code skeleton_walk.png} compatibility constructor.</li>
 * </ul>
 */
public class DirectionalAnimation implements Disposable {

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

    public enum AnimState {
        IDLE,
        RUNNING,
        SHOOTING,
        DODGING,
        DEATH
    }

    public enum CharacterSkin {
        STAR_SOLDIER,
        FARREL,
        LEGACY_6WAY
    }

    private static final int DIRECTION_COUNT = 8;
    private static final int STAR_SOLDIER_COLS = 10;
    private static final int STAR_SOLDIER_ROWS = 32;
    private static final int FARREL_COLS = 8;
    private static final int FARREL_ROWS = 2;
    private static final float STAR_SOLDIER_RENDER_SIZE = 64f;
    private static final float DEFAULT_RENDER_SIZE = 48f;

    // Direction index (0=DOWN..7=DOWN_RIGHT) -> column in farelsheet.png (0=RIGHT clockwise to 7=UP_RIGHT)
    private static final int[] FARREL_COL_FOR_DIR = new int[] { 2, 3, 4, 5, 6, 7, 0, 1 };

    private final CharacterSkin skin;
    private final Texture texture;

    private final Animation<TextureRegion>[] runAnims;
    private final Animation<TextureRegion>[] idleAnims;
    private final Animation<TextureRegion>[] shootAnims;
    private final Animation<TextureRegion>[] dodgeAnims;
    private final Animation<TextureRegion>[] deathAnims;

    private AnimState animState = AnimState.IDLE;
    private Direction facing = Direction.DOWN;
    private boolean isMoving = false;
    private float walkStateTime = 0f;
    private float idleStateTime = 0f;
    private float actionStateTime = 0f;
    private float shootOverlayTimer = 0f;
    private float shootOverlayDuration = 0.22f;
    private float walkFrameDuration;
    private float idleFrameDuration;

    public static DirectionalAnimation createStarSoldier() {
        return new DirectionalAnimation(CharacterSkin.STAR_SOLDIER);
    }

    public static DirectionalAnimation createFarrel() {
        return new DirectionalAnimation(CharacterSkin.FARREL);
    }

    @SuppressWarnings("unchecked")
    public DirectionalAnimation(CharacterSkin skin) {
        this.skin = skin;
        this.runAnims = new Animation[DIRECTION_COUNT];
        this.idleAnims = new Animation[DIRECTION_COUNT];
        this.shootAnims = new Animation[DIRECTION_COUNT];
        this.dodgeAnims = new Animation[DIRECTION_COUNT];
        this.deathAnims = new Animation[DIRECTION_COUNT];

        if (skin == CharacterSkin.FARREL) {
            this.walkFrameDuration = 0.12f;
            this.idleFrameDuration = 0.12f;
            this.shootOverlayDuration = 0.16f;
            this.texture = new Texture(Gdx.files.internal("farelsheet.png"));
            Texture.TextureFilter filter = (texture.getWidth() >= 2048 || texture.getHeight() >= 2048)
                ? Texture.TextureFilter.Linear
                : Texture.TextureFilter.Nearest;
            this.texture.setFilter(filter, filter);

            TextureRegion[][] grid = sliceGrid(texture, FARREL_COLS, FARREL_ROWS);
            for (int dir = 0; dir < DIRECTION_COUNT; dir++) {
                int col = FARREL_COL_FOR_DIR[dir];
                TextureRegion baseFrame = grid[0][col];
                TextureRegion shootFrame = grid[1][col];

                Animation<TextureRegion> idle = new Animation<TextureRegion>(0.12f, baseFrame);
                Animation<TextureRegion> run = new Animation<TextureRegion>(0.12f, baseFrame);
                Animation<TextureRegion> dodge = new Animation<TextureRegion>(0.12f, baseFrame);
                Animation<TextureRegion> death = new Animation<TextureRegion>(0.12f, baseFrame);
                Animation<TextureRegion> shoot = new Animation<TextureRegion>(0.16f, shootFrame);

                idleAnims[dir] = idle;
                runAnims[dir] = run;
                dodgeAnims[dir] = dodge;
                deathAnims[dir] = death;
                shootAnims[dir] = shoot;
            }
        } else {
            // STAR_SOLDIER: 10 cols x 32 rows (resolution-independent grid slicing)
            // Band 0 (0..7): Run, Band 1 (8..15): Death, Band 2 (16..23): Shooting & Ready Idle, Band 3 (24..31): Jump/Dodge
            this.walkFrameDuration = 0.065f;
            this.idleFrameDuration = 0.15f;
            this.shootOverlayDuration = 0.22f;
            this.texture = new Texture(Gdx.files.internal("star_soldier.png"));
            Texture.TextureFilter filter = (texture.getWidth() >= 2048 || texture.getHeight() >= 2048)
                ? Texture.TextureFilter.Linear
                : Texture.TextureFilter.Nearest;
            this.texture.setFilter(filter, filter);

            TextureRegion[][] grid = sliceGrid(texture, STAR_SOLDIER_COLS, STAR_SOLDIER_ROWS);
            for (int dir = 0; dir < DIRECTION_COUNT; dir++) {
                runAnims[dir] = makeAnim(grid[dir], walkFrameDuration, Animation.PlayMode.LOOP);
                deathAnims[dir] = makeAnim(grid[8 + dir], 0.085f, Animation.PlayMode.NORMAL);
                shootAnims[dir] = makeAnim(grid[16 + dir], 0.028f, Animation.PlayMode.NORMAL);
                dodgeAnims[dir] = makeAnim(grid[24 + dir], 0.024f, Animation.PlayMode.NORMAL);
                idleAnims[dir] = new Animation<TextureRegion>(idleFrameDuration, grid[16 + dir][0]);
            }
        }
    }

    /**
     * Compatibility constructor for legacy 6-way sheets (e.g. {@code skeleton_walk.png} in {@code WalkingAnimationTest}).
     */
    @SuppressWarnings("unchecked")
    public DirectionalAnimation(String internalPath, int frameWidth, int frameHeight,
                                float defaultWalkDuration, float defaultIdleDuration) {
        this.skin = CharacterSkin.LEGACY_6WAY;
        this.walkFrameDuration = defaultWalkDuration;
        this.idleFrameDuration = defaultIdleDuration;
        this.texture = new Texture(Gdx.files.internal(internalPath));
        this.texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);

        TextureRegion[][] grid = TextureRegion.split(texture, frameWidth, frameHeight);
        Animation<TextureRegion> animLeft = makeAnim(grid[0], walkFrameDuration, Animation.PlayMode.LOOP);
        Animation<TextureRegion> animRight = makeAnim(grid[1], walkFrameDuration, Animation.PlayMode.LOOP);
        Animation<TextureRegion> animDown = makeAnim(grid[2], walkFrameDuration, Animation.PlayMode.LOOP);
        Animation<TextureRegion> animUp = makeAnim(grid[3], walkFrameDuration, Animation.PlayMode.LOOP);
        Animation<TextureRegion> animUpRight = makeAnim(grid[4], walkFrameDuration, Animation.PlayMode.LOOP);
        Animation<TextureRegion> animUpLeft = makeAnim(grid[5], walkFrameDuration, Animation.PlayMode.LOOP);
        Animation<TextureRegion> animIdle = makeAnim(grid[6], idleFrameDuration, Animation.PlayMode.LOOP);

        this.runAnims = new Animation[DIRECTION_COUNT];
        this.idleAnims = new Animation[DIRECTION_COUNT];
        this.shootAnims = new Animation[DIRECTION_COUNT];
        this.dodgeAnims = new Animation[DIRECTION_COUNT];
        this.deathAnims = new Animation[DIRECTION_COUNT];

        runAnims[Direction.DOWN.index] = animDown;
        runAnims[Direction.DOWN_LEFT.index] = animLeft;
        runAnims[Direction.LEFT.index] = animLeft;
        runAnims[Direction.UP_LEFT.index] = animUpLeft;
        runAnims[Direction.UP.index] = animUp;
        runAnims[Direction.UP_RIGHT.index] = animUpRight;
        runAnims[Direction.RIGHT.index] = animRight;
        runAnims[Direction.DOWN_RIGHT.index] = animRight;

        for (int dir = 0; dir < DIRECTION_COUNT; dir++) {
            idleAnims[dir] = (dir == Direction.DOWN.index)
                ? animIdle
                : new Animation<TextureRegion>(idleFrameDuration, runAnims[dir].getKeyFrames()[0]);
            shootAnims[dir] = runAnims[dir];
            dodgeAnims[dir] = runAnims[dir];
            deathAnims[dir] = idleAnims[dir];
        }
    }

    public DirectionalAnimation(String internalPath, int frameWidth, int frameHeight, float defaultFrameDuration) {
        this(internalPath, frameWidth, frameHeight, defaultFrameDuration, defaultFrameDuration);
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

    private static Animation<TextureRegion> makeAnim(TextureRegion[] frames, float duration, Animation.PlayMode mode) {
        Animation<TextureRegion> anim = new Animation<TextureRegion>(duration, frames);
        anim.setPlayMode(mode);
        return anim;
    }

    /**
     * Updates movement state, 8-way facing direction toward crosshair, and active animation timers.
     */
    public void update(float delta, float moveX, float moveY, float aimDx, float aimDy) {
        if (animState == AnimState.DEATH) {
            actionStateTime += delta;
            isMoving = false;
            return;
        }

        boolean moving = (Math.abs(moveX) > 0.01f || Math.abs(moveY) > 0.01f);
        this.isMoving = moving;

        if (moving) {
            walkStateTime += delta;
        } else {
            walkStateTime = 0f;
            idleStateTime += delta;
        }

        if (animState == AnimState.DODGING) {
            actionStateTime += delta;
            if (shootOverlayTimer > 0f) {
                shootOverlayTimer = Math.max(0f, shootOverlayTimer - delta);
            }
            updateFacingFromVectors(moveX, moveY, aimDx, aimDy);
            return;
        }

        updateFacingFromVectors(aimDx, aimDy, moveX, moveY);

        if (shootOverlayTimer > 0f) {
            shootOverlayTimer = Math.max(0f, shootOverlayTimer - delta);
            actionStateTime += delta;
            if (shootOverlayTimer > 0f) {
                animState = AnimState.SHOOTING;
                return;
            }
        }

        animState = moving ? AnimState.RUNNING : AnimState.IDLE;
    }

    public void update(float delta, float moveX, float moveY) {
        update(delta, moveX, moveY, 0f, -1f);
    }

    private void updateFacingFromVectors(float primaryX, float primaryY, float fallbackX, float fallbackY) {
        float dx = primaryX;
        float dy = primaryY;
        if (Math.abs(dx) < 0.001f && Math.abs(dy) < 0.001f) {
            dx = fallbackX;
            dy = fallbackY;
        }
        if (Math.abs(dx) <= 0.001f && Math.abs(dy) <= 0.001f) {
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

    public void triggerShoot() {
        if (animState == AnimState.DEATH || animState == AnimState.DODGING) {
            return;
        }
        this.shootOverlayTimer = shootOverlayDuration;
        this.actionStateTime = 0f;
        this.animState = AnimState.SHOOTING;
    }

    public void startDodge(float dirX, float dirY) {
        if (animState == AnimState.DEATH) {
            return;
        }
        this.animState = AnimState.DODGING;
        this.actionStateTime = 0f;
        this.shootOverlayTimer = 0f;
        updateFacingFromVectors(dirX, dirY, 0f, -1f);
    }

    public void endDodge() {
        if (animState == AnimState.DODGING) {
            this.animState = isMoving ? AnimState.RUNNING : AnimState.IDLE;
            this.actionStateTime = 0f;
        }
    }

    public void triggerDeath() {
        this.animState = AnimState.DEATH;
        this.actionStateTime = 0f;
        this.shootOverlayTimer = 0f;
        this.isMoving = false;
    }

    public void resetState() {
        this.animState = AnimState.IDLE;
        this.facing = Direction.DOWN;
        this.isMoving = false;
        this.walkStateTime = 0f;
        this.idleStateTime = 0f;
        this.actionStateTime = 0f;
        this.shootOverlayTimer = 0f;
    }

    public TextureRegion getCurrentFrame() {
        int idx = facing.index;
        switch (animState) {
            case DEATH:
                return deathAnims[idx].getKeyFrame(actionStateTime, false);
            case DODGING:
                return dodgeAnims[idx].getKeyFrame(actionStateTime, false);
            case SHOOTING:
                return shootAnims[idx].getKeyFrame(actionStateTime, false);
            case RUNNING:
                return runAnims[idx].getKeyFrame(walkStateTime, true);
            case IDLE:
            default:
                return idleAnims[idx].getKeyFrame(idleStateTime, true);
        }
    }

    public int getCurrentFrameIndex() {
        int idx = facing.index;
        switch (animState) {
            case DEATH:
                return deathAnims[idx].getKeyFrameIndex(actionStateTime);
            case DODGING:
                return dodgeAnims[idx].getKeyFrameIndex(actionStateTime);
            case SHOOTING:
                return shootAnims[idx].getKeyFrameIndex(actionStateTime);
            case RUNNING:
                return runAnims[idx].getKeyFrameIndex(walkStateTime);
            case IDLE:
            default:
                return idleAnims[idx].getKeyFrameIndex(idleStateTime);
        }
    }

    public Animation<TextureRegion> getWalkAnimation(Direction dir) {
        return runAnims[(dir != null ? dir : Direction.DOWN).index];
    }

    public Animation<TextureRegion> getIdleAnimation() {
        return idleAnims[Direction.DOWN.index];
    }

    public Animation<TextureRegion> getActiveAnimation() {
        int idx = facing.index;
        switch (animState) {
            case DEATH:
                return deathAnims[idx];
            case DODGING:
                return dodgeAnims[idx];
            case SHOOTING:
                return shootAnims[idx];
            case RUNNING:
                return runAnims[idx];
            case IDLE:
            default:
                return idleAnims[idx];
        }
    }

    public void draw(SpriteBatch batch, float x, float y, float width, float height) {
        TextureRegion frame = getCurrentFrame();
        if (frame != null) {
            batch.draw(frame, x, y, width, height);
        }
    }

    public float getDesiredRenderSize() {
        return (skin == CharacterSkin.STAR_SOLDIER) ? STAR_SOLDIER_RENDER_SIZE : DEFAULT_RENDER_SIZE;
    }

    public CharacterSkin getSkin() {
        return skin;
    }

    public AnimState getAnimState() {
        return animState;
    }

    public Direction getFacing() {
        return facing;
    }

    public void setFacing(Direction facing) {
        if (facing != null) {
            this.facing = facing;
        }
    }

    public boolean isMoving() {
        return isMoving;
    }

    public void setMoving(boolean moving) {
        this.isMoving = moving;
        if (animState == AnimState.IDLE || animState == AnimState.RUNNING) {
            this.animState = moving ? AnimState.RUNNING : AnimState.IDLE;
        }
    }

    public float getWalkStateTime() {
        return walkStateTime;
    }

    public void setWalkStateTime(float walkStateTime) {
        this.walkStateTime = walkStateTime;
    }

    public float getIdleStateTime() {
        return idleStateTime;
    }

    public void setIdleStateTime(float idleStateTime) {
        this.idleStateTime = idleStateTime;
    }

    public float getFrameDuration() {
        return walkFrameDuration;
    }

    public void setFrameDuration(float duration) {
        this.walkFrameDuration = Math.max(0.01f, duration);
        for (int dir = 0; dir < DIRECTION_COUNT; dir++) {
            if (runAnims[dir] != null) {
                runAnims[dir].setFrameDuration(this.walkFrameDuration);
            }
        }
    }

    public float getIdleFrameDuration() {
        return idleFrameDuration;
    }

    public void setIdleFrameDuration(float duration) {
        this.idleFrameDuration = Math.max(0.01f, duration);
        for (int dir = 0; dir < DIRECTION_COUNT; dir++) {
            if (idleAnims[dir] != null) {
                idleAnims[dir].setFrameDuration(this.idleFrameDuration);
            }
        }
    }

    public Texture getTexture() {
        return texture;
    }

    @Override
    public void dispose() {
        if (texture != null) {
            texture.dispose();
        }
    }
}
