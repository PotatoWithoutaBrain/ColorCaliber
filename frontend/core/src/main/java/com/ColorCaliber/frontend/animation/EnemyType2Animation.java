package com.ColorCaliber.frontend.animation;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;

/**
 * Handles 8-directional animations for Enemy Type 2 using {@code enemy_2_sprite.png}.
 *
 * <p>Sprite sheet layout (4096x6400, 16 columns x 25 rows, 256x256 per frame, 400 frames total).
 * Each animation spans 80 frames (8 directions x 10 frames per direction):
 * <ul>
 *   <li>Frames   0..79  (Rows  0..4 ): Circular shooting (360-degree spin attack)</li>
 *   <li>Frames  80..159 (Rows  5..9 ): Walk / jog cycle</li>
 *   <li>Frames 160..239 (Rows 10..14): Running cycle</li>
 *   <li>Frames 240..319 (Rows 15..19): Death animation</li>
 *   <li>Frames 320..399 (Rows 20..24): Directional shooting animation</li>
 * </ul>
 *
 * <p>Direction order within each 80-frame band (10 frames each):
 * 0 = DOWN, 1 = DOWN_LEFT, 2 = LEFT, 3 = UP_LEFT, 4 = UP, 5 = UP_RIGHT, 6 = RIGHT, 7 = DOWN_RIGHT.
 *
 * <p>The underlying texture and animation tables are shared across all pooled Enemy instances
 * to avoid duplicating the 4096x6400 spritesheet in GPU memory.
 */
public class EnemyType2Animation {

    public enum AnimState {
        RUNNING,
        SHOOTING,
        CIRCULAR_SHOOTING,
        DEATH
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

    private static final String SPRITE_PATH = "enemy_2_sprite.png";
    private static final int FRAME_WIDTH = 256;
    private static final int FRAME_HEIGHT = 256;
    private static final int SHEET_COLS = 16;
    private static final int DIRECTION_COUNT = 8;
    private static final int FRAMES_PER_DIRECTION = 10;

    private static final int BAND_CIRCULAR_SHOOT = 0;   // Frames   0..79
    private static final int BAND_RUN = 160;            // Frames 160..239
    private static final int BAND_DEATH = 240;          // Frames 240..319
    private static final int BAND_SHOOT = 320;          // Frames 320..399

    private static final float RUN_FRAME_DURATION = 0.075f;
    private static final float SHOOT_FRAME_DURATION = 0.055f;
    private static final float CIRCULAR_SHOOT_FRAME_DURATION = 0.065f;
    private static final float DEATH_FRAME_DURATION = 0.08f;

    // Shared GPU resources across all Enemy Type 2 instances
    private static Texture sharedTexture;
    private static Animation<TextureRegion>[] runAnims;
    private static Animation<TextureRegion>[] shootAnims;
    private static Animation<TextureRegion>[] circularShootAnims;
    private static Animation<TextureRegion>[] deathAnims;
    private static boolean loadAttempted = false;
    private static boolean loaded = false;

    private AnimState state = AnimState.RUNNING;
    private Direction facing = Direction.DOWN;
    private float stateTime = 0f;

    public EnemyType2Animation() {
        ensureSharedResourcesLoaded();
    }

    @SuppressWarnings("unchecked")
    private static void ensureSharedResourcesLoaded() {
        if (loadAttempted) {
            return;
        }
        loadAttempted = true;

        if (Gdx.files == null || !Gdx.files.internal(SPRITE_PATH).exists()) {
            return;
        }

        try {
            sharedTexture = new Texture(Gdx.files.internal(SPRITE_PATH));
            sharedTexture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);

            TextureRegion[][] grid = TextureRegion.split(sharedTexture, FRAME_WIDTH, FRAME_HEIGHT);

            runAnims = buildDirectionalAnims(grid, BAND_RUN, RUN_FRAME_DURATION, Animation.PlayMode.LOOP);
            shootAnims = buildDirectionalAnims(grid, BAND_SHOOT, SHOOT_FRAME_DURATION, Animation.PlayMode.NORMAL);
            circularShootAnims = buildDirectionalAnims(grid, BAND_CIRCULAR_SHOOT, CIRCULAR_SHOOT_FRAME_DURATION, Animation.PlayMode.NORMAL);
            deathAnims = buildDirectionalAnims(grid, BAND_DEATH, DEATH_FRAME_DURATION, Animation.PlayMode.NORMAL);

            loaded = true;
        } catch (Exception e) {
            if (Gdx.app != null) {
                Gdx.app.error("EnemyType2Animation", "Could not load " + SPRITE_PATH + ": " + e.getMessage());
            }
            disposeSharedResources();
            loadAttempted = true;
        }
    }

    @SuppressWarnings("unchecked")
    private static Animation<TextureRegion>[] buildDirectionalAnims(
        TextureRegion[][] grid, int bandStartIndex, float frameDuration, Animation.PlayMode playMode
    ) {
        Animation<TextureRegion>[] anims = new Animation[DIRECTION_COUNT];
        for (int dir = 0; dir < DIRECTION_COUNT; dir++) {
            TextureRegion[] frames = new TextureRegion[FRAMES_PER_DIRECTION];
            int dirStart = bandStartIndex + dir * FRAMES_PER_DIRECTION;
            for (int f = 0; f < FRAMES_PER_DIRECTION; f++) {
                int linearIdx = dirStart + f;
                int row = linearIdx / SHEET_COLS;
                int col = linearIdx % SHEET_COLS;
                frames[f] = grid[row][col];
            }
            Animation<TextureRegion> anim = new Animation<TextureRegion>(frameDuration, frames);
            anim.setPlayMode(playMode);
            anims[dir] = anim;
        }
        return anims;
    }

    public static boolean isAvailable() {
        ensureSharedResourcesLoaded();
        return loaded;
    }

    public static void disposeSharedResources() {
        if (sharedTexture != null) {
            sharedTexture.dispose();
            sharedTexture = null;
        }
        runAnims = null;
        shootAnims = null;
        circularShootAnims = null;
        deathAnims = null;
        loaded = false;
        loadAttempted = false;
    }

    public void reset() {
        this.state = AnimState.RUNNING;
        this.facing = Direction.DOWN;
        this.stateTime = 0f;
    }

    public void update(float delta) {
        stateTime += delta;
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

    public Direction getFacing() {
        return facing;
    }

    public float getStateTime() {
        return stateTime;
    }

    public int getCurrentFrameIndex() {
        Animation<TextureRegion> anim = getActiveAnimation();
        if (anim == null) {
            return 0;
        }
        return anim.getKeyFrameIndex(stateTime);
    }

    public boolean isCurrentAnimationFinished() {
        Animation<TextureRegion> anim = getActiveAnimation();
        if (anim == null) {
            return true;
        }
        return anim.isAnimationFinished(stateTime);
    }

    public float getCurrentAnimationProgress() {
        Animation<TextureRegion> anim = getActiveAnimation();
        if (anim == null || anim.getAnimationDuration() <= 0f) {
            return 1f;
        }
        return MathUtils.clamp(stateTime / anim.getAnimationDuration(), 0f, 1f);
    }

    private Animation<TextureRegion> getActiveAnimation() {
        if (!loaded) {
            return null;
        }
        int dirIdx = facing.index;
        switch (state) {
            case SHOOTING:
                return shootAnims[dirIdx];
            case CIRCULAR_SHOOTING:
                return circularShootAnims[dirIdx];
            case DEATH:
                return deathAnims[dirIdx];
            case RUNNING:
            default:
                return runAnims[dirIdx];
        }
    }

    public TextureRegion getCurrentFrame() {
        Animation<TextureRegion> anim = getActiveAnimation();
        if (anim == null) {
            return null;
        }
        boolean looping = (state == AnimState.RUNNING);
        return anim.getKeyFrame(stateTime, looping);
    }

    public void draw(SpriteBatch batch, float x, float y, float width, float height) {
        TextureRegion frame = getCurrentFrame();
        if (frame != null) {
            batch.draw(frame, x, y, width, height);
        }
    }
}
