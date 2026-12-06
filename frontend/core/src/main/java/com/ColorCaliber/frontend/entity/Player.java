package com.ColorCaliber.frontend.entity;

import com.ColorCaliber.frontend.animation.DirectionalAnimation;
import com.ColorCaliber.frontend.hud.HudEventListener;
import com.ColorCaliber.frontend.manager.AssetManager;
import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.pool.BulletPool;
import com.ColorCaliber.frontend.state.tutorial.TutorialEventListener;
import com.ColorCaliber.frontend.weapon.ShotgunWeapon;
import com.ColorCaliber.frontend.weapon.SimpleWeapon;
import com.ColorCaliber.frontend.weapon.SmgWeapon;
import com.ColorCaliber.frontend.weapon.Weapon;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Disposable;

/**
 * Represents the user-controlled Player in ColorCaliber.
 * Uses the 8-way Star Soldier sprite sheet (run, shooting, death, jump/dodging),
 * scaled to span roughly 1 isometric grid tile on screen.
 */
public class Player extends Entity implements Disposable {
    private static final float DEFAULT_SIZE = 32f;
    private static final float BASE_SPEED = 240f;
    private static final float MOVE_ACCEL = 22f;
    private static final float MOVE_DECEL = 18f;
    private static final float DEFAULT_SPRITE_RENDER_SIZE = 48f;

    private static final float ISO_TILE_WIDTH = 64f;
    private static final float ISO_TILE_HEIGHT = 32f;
    private static final float INPUT_DEADZONE = 0.2f;

    private float maxHp;
    private float hp;
    private float speedMultiplier;
    private float aimAngleRad;

    private float targetX;
    private float targetY;
    private float moveDirX;
    private float moveDirY;
    private float velX;
    private float velY;
    private boolean shootJustPressed;
    private boolean shootHeld;

    // Dodge Roll state & parameters
    public static final float ROLL_DISTANCE_TILES = 1.5f;
    public static final float ROLL_DURATION = 0.24f;
    public static final float ROLL_COOLDOWN = 0.25f;
    public static final float SCREEN_Y_DASH_MULTIPLIER = 1.35f;

    private final Vector2 dashDir = new Vector2();
    private final Vector2 dashDelta = new Vector2();

    private boolean isDodgeRolling;
    private float rollTimer;
    private float rollCooldownTimer;
    private float rollStartX;
    private float rollStartY;
    private float rollTargetX;
    private float rollTargetY;
    private float rollDirX;
    private float rollDirY;
    private boolean dodgeRollJustPressed;

    // Ghost trail for dodge roll placeholder visuals
    private static final int TRAIL_COUNT = 3;
    private final float[] trailX = new float[TRAIL_COUNT];
    private final float[] trailY = new float[TRAIL_COUNT];
    private final float[] trailAlpha = new float[TRAIL_COUNT];

    private float hitFlashTimer;
    private float redGridDamageTimer;

    private Weapon weapon;
    private boolean weaponUpgraded;
    private boolean dotUpgradeOwned;

    private HudEventListener hudListener;
    private TutorialEventListener tutorialListener;
    private int lastNotifiedLives = MAX_LIVES;
    private float lastNotifiedDodgeCharge = 1f;
    private float dropOffsetY = 0f;
    private boolean spawnTintActive = false;

    private final float arenaWidth;
    private final float arenaHeight;

    private DirectionalAnimation directionalAnimation;

    public static final int MAX_LIVES = 10;

    public Player(float startX, float startY, float arenaWidth, float arenaHeight) {
        super(startX, startY, DEFAULT_SIZE, DEFAULT_SIZE, new Color(0.2f, 0.9f, 0.35f, 1f));
        this.arenaWidth = arenaWidth;
        this.arenaHeight = arenaHeight;
        this.maxHp = MAX_LIVES;
        this.hp = maxHp;
        this.speedMultiplier = 1f;
        this.aimAngleRad = MathUtils.PI * 0.5f; // facing straight up by default
        this.targetX = startX;
        this.targetY = startY + 100f;
        this.weapon = new SimpleWeapon();
        this.weaponUpgraded = false;
        this.dotUpgradeOwned = false;

        initAnimation();
    }

    private void initAnimation() {
        if (Gdx.files == null) {
            return;
        }
        try {
            if (Gdx.files.internal("star_soldier.png").exists()) {
                this.directionalAnimation = DirectionalAnimation.createStarSoldier();
            } else if (Gdx.files.internal("skeleton_walk.png").exists()) {
                this.directionalAnimation = new DirectionalAnimation("skeleton_walk.png", 64, 64, 0.08f, 0.09f);
            }
        } catch (Exception e) {
            Gdx.app.error("Player", "Could not load player sheet: " + e.getMessage());
            this.directionalAnimation = null;
        }
    }

    public void reset(float startX, float startY) {
        setPosition(startX, startY);
        this.hp = maxHp;
        this.speedMultiplier = 1f;
        this.hitFlashTimer = 0f;
        this.redGridDamageTimer = 0f;
        this.moveDirX = 0f;
        this.moveDirY = 0f;
        this.velX = 0f;
        this.velY = 0f;
        this.aimAngleRad = MathUtils.PI * 0.5f;
        this.targetX = startX;
        this.targetY = startY + 100f;
        this.weapon = new SimpleWeapon();
        this.weaponUpgraded = false;
        this.dotUpgradeOwned = false;

        this.isDodgeRolling = false;
        this.rollTimer = 0f;
        this.rollCooldownTimer = 0f;
        this.dodgeRollJustPressed = false;
        this.rollDirX = 0f;
        this.rollDirY = 0f;
        this.dropOffsetY = 0f;
        this.spawnTintActive = false;
        for (int i = 0; i < TRAIL_COUNT; i++) {
            trailAlpha[i] = 0f;
        }

        if (directionalAnimation != null) {
            directionalAnimation.resetState();
        }

        this.lastNotifiedLives = getLives();
        this.lastNotifiedDodgeCharge = getDodgeChargeRatio();
        notifyAllHudStats();
    }

    public void setHudListener(HudEventListener hudListener) {
        this.hudListener = hudListener;
        notifyAllHudStats();
    }

    public void setTutorialListener(TutorialEventListener tutorialListener) {
        this.tutorialListener = tutorialListener;
    }

    public void setDropOffsetY(float dropOffsetY) {
        this.dropOffsetY = dropOffsetY;
    }

    public float getDropOffsetY() {
        return dropOffsetY;
    }

    public void setSpawnTintActive(boolean spawnTintActive) {
        this.spawnTintActive = spawnTintActive;
    }

    public void notifyAllHudStats() {
        if (hudListener == null) {
            return;
        }
        this.lastNotifiedLives = getLives();
        this.lastNotifiedDodgeCharge = getDodgeChargeRatio();
        hudListener.onLivesChanged(lastNotifiedLives, MAX_LIVES);
        hudListener.onDodgeChargeChanged(lastNotifiedDodgeCharge);
        hudListener.onWeaponChanged(getWeaponDisplayName(), getCaliberColorKey());
    }

    public int getLives() {
        if (hp <= 0f || maxHp <= 0f) {
            return 0;
        }
        return MathUtils.clamp((int) Math.ceil((hp / maxHp) * MAX_LIVES), 0, MAX_LIVES);
    }

    /**
     * Restores half a heart (1 life unit), clamped to MAX_LIVES, and notifies the HUD.
     */
    public void restoreHalfHeart() {
        this.hp = Math.min(maxHp, this.hp + 1f);
        notifyLivesIfChanged();
    }

    /**
     * Sets Tian's exact life count in half-heart units (0..MAX_LIVES) and notifies the HUD.
     */
    public void setLives(int lives) {
        int clamped = MathUtils.clamp(lives, 0, MAX_LIVES);
        this.hp = clamped;
        this.lastNotifiedLives = clamped;
        if (hudListener != null) {
            hudListener.onLivesChanged(clamped, MAX_LIVES);
        }
    }

    public float getDodgeChargeRatio() {
        if (isDodgeRolling) {
            return 1f - getRollProgress();
        }
        if (rollCooldownTimer > 0f) {
            return MathUtils.clamp(1f - (rollCooldownTimer / ROLL_COOLDOWN), 0f, 1f);
        }
        return 1f;
    }

    public String getWeaponDisplayName() {
        return weapon != null ? weapon.getName() : "Straight Blaster";
    }

    public String getCaliberColorKey() {
        if (weapon instanceof ShotgunWeapon) {
            return AssetManager.CALIBER_RED;
        }
        if (weapon instanceof SmgWeapon) {
            return AssetManager.CALIBER_GREEN;
        }
        return AssetManager.CALIBER_CYAN;
    }

    private void notifyLivesIfChanged() {
        int currentLives = getLives();
        if (currentLives != lastNotifiedLives) {
            lastNotifiedLives = currentLives;
            if (hudListener != null) {
                hudListener.onLivesChanged(currentLives, MAX_LIVES);
            }
        }
    }

    private void notifyDodgeChargeIfChanged() {
        float charge = getDodgeChargeRatio();
        boolean reachedFull = (lastNotifiedDodgeCharge < 1f && charge >= 1f);
        if (reachedFull || Math.abs(charge - lastNotifiedDodgeCharge) >= 0.01f) {
            lastNotifiedDodgeCharge = charge;
            if (hudListener != null) {
                hudListener.onDodgeChargeChanged(charge);
            }
        }
    }

    /**
     * Updates movement direction, cursor target position for aiming, shooting triggers,
     * and dodge roll trigger.
     */
    public void setInput(float moveDirX, float moveDirY, float targetX, float targetY,
                         boolean shootJustPressed, boolean shootHeld,
                         boolean dodgeRollJustPressed) {
        this.moveDirX = moveDirX;
        this.moveDirY = moveDirY;
        this.targetX = targetX;
        this.targetY = targetY;
        this.aimAngleRad = MathUtils.atan2(targetY - getCenterY(), targetX - getCenterX());
        this.shootJustPressed = shootJustPressed;
        this.shootHeld = shootHeld;
        this.dodgeRollJustPressed = dodgeRollJustPressed;
    }

    public void setInput(float moveDirX, float moveDirY, float targetX, float targetY,
                         boolean shootJustPressed, boolean shootHeld,
                         boolean spaceJustPressed, boolean spaceHeld) {
        setInput(moveDirX, moveDirY, targetX, targetY, shootJustPressed, shootHeld, spaceJustPressed);
    }

    public void setJumpInput(boolean spaceJustPressed, boolean spaceHeld) {
        this.dodgeRollJustPressed = spaceJustPressed;
    }

    public void setInput(float moveDirX, float moveDirY, float targetX, float targetY,
                         boolean shootJustPressed, boolean shootHeld) {
        setInput(moveDirX, moveDirY, targetX, targetY, shootJustPressed, shootHeld, false);
    }

    public void setInput(float moveDirX, float moveDirY, boolean shootJustPressed, boolean shootHeld) {
        setInput(moveDirX, moveDirY, this.targetX, this.targetY, shootJustPressed, shootHeld, false);
    }

    public void setInput(boolean shootJustPressed, boolean shootHeld) {
        setInput(this.moveDirX, this.moveDirY, this.targetX, this.targetY, shootJustPressed, shootHeld, false);
    }

    /**
     * Initiates a 1.5-tile dodge roll with invincibility frames (i-frames).
     * Roll direction follows current movement (WASD) if moving,
     * or character facing direction (towards crosshair) if stationary.
     */
    public void startDodgeRoll() {
        if (isDodgeRolling || rollCooldownTimer > 0f) return;

        this.isDodgeRolling = true;
        this.rollTimer = 0f;
        this.rollStartX = x;
        this.rollStartY = y;

        int signX = toAxisSign(moveDirX, INPUT_DEADZONE);
        int signY = toAxisSign(moveDirY, INPUT_DEADZONE);

        // Stationary: fall back to current facing direction (towards crosshair)
        if (signX == 0 && signY == 0) {
            DirectionalAnimation.Direction facing = (directionalAnimation != null)
                ? directionalAnimation.getFacing()
                : DirectionalAnimation.Direction.DOWN;

            switch (facing) {
                case UP_RIGHT:   signX =  1; signY =  1; break;
                case UP_LEFT:    signX = -1; signY =  1; break;
                case DOWN_RIGHT: signX =  1; signY = -1; break;
                case DOWN_LEFT:  signX = -1; signY = -1; break;
                case RIGHT:      signX =  1; signY =  0; break;
                case LEFT:       signX = -1; signY =  0; break;
                case UP:         signX =  0; signY =  1; break;
                case DOWN:
                default:         signX =  0; signY = -1; break;
            }
        }

        this.rollDirX = signX;
        this.rollDirY = signY;

        if (directionalAnimation != null) {
            directionalAnimation.startDodge(rollDirX, rollDirY);
        }

        // Normalize 8-way screen input first so all directions start at unit length 1.0f,
        // then apply 1.35f vertical compensation for the 2:1 rotated diamond grid:
        // - Horizontal: 1.5 grid diagonals (96px)
        // - Vertical: ~2.025 grid diagonals (64.8px)
        dashDir.set(signX, signY).nor();
        float horizontalDashDist = ROLL_DISTANCE_TILES * ISO_TILE_WIDTH;
        float verticalDashDist = ROLL_DISTANCE_TILES * ISO_TILE_HEIGHT * SCREEN_Y_DASH_MULTIPLIER;
        dashDelta.set(
            dashDir.x * horizontalDashDist,
            dashDir.y * verticalDashDist
        );

        this.rollTargetX = MathUtils.clamp(x + dashDelta.x, 0f, arenaWidth - width);
        this.rollTargetY = MathUtils.clamp(y + dashDelta.y, 0f, arenaHeight - height);

        // Initialize ghost trail
        for (int i = 0; i < TRAIL_COUNT; i++) {
            trailX[i] = x;
            trailY[i] = y;
            trailAlpha[i] = 0f;
        }
        AudioManager.getInstance().playDodgeRollSound();
        if (tutorialListener != null) {
            tutorialListener.onPlayerDashed();
        }
    }

    public void startJump(int tiles) {
        startDodgeRoll();
    }

    public void startJump(float tiles) {
        startDodgeRoll();
    }

    private static int toAxisSign(float value, float deadzone) {
        if (value > deadzone) return 1;
        if (value < -deadzone) return -1;
        return 0;
    }

    @Override
    public void update(float delta) {
        if (rollCooldownTimer > 0f) {
            rollCooldownTimer -= delta;
        }

        // Trigger dodge roll immediately upon Space press
        if (dodgeRollJustPressed && !isDodgeRolling && rollCooldownTimer <= 0f) {
            startDodgeRoll();
        }

        if (isDodgeRolling) {
            rollTimer += delta;
            float progress = Math.min(1f, rollTimer / ROLL_DURATION);

            // Front-loaded cubic ease-out so the burst of speed happens on Frame 1
            float ease = Interpolation.pow3Out.apply(progress);
            x = MathUtils.lerp(rollStartX, rollTargetX, ease);
            y = MathUtils.lerp(rollStartY, rollTargetY, ease);

            // Record ghost trail samples
            int trailIdx = Math.min(TRAIL_COUNT - 1, (int)(progress * TRAIL_COUNT));
            trailX[trailIdx] = x;
            trailY[trailIdx] = y;
            trailAlpha[trailIdx] = 0.45f * (1f - progress);

            if (progress >= 1f) {
                x = rollTargetX;
                y = rollTargetY;
                isDodgeRolling = false;
                rollCooldownTimer = ROLL_COOLDOWN;
                velX = moveDirX * BASE_SPEED * speedMultiplier * 0.6f;
                velY = moveDirY * BASE_SPEED * speedMultiplier * 0.6f;
                if (directionalAnimation != null) {
                    directionalAnimation.endDodge();
                }
            }
        } else {
            // Smooth, responsive velocity damping for fluid ground movement
            float targetVelX = moveDirX * BASE_SPEED * speedMultiplier;
            float targetVelY = moveDirY * BASE_SPEED * speedMultiplier;
            boolean hasInput = (Math.abs(moveDirX) > 0.01f || Math.abs(moveDirY) > 0.01f);
            float rate = hasInput ? MOVE_ACCEL : MOVE_DECEL;
            float blend = 1f - (float) Math.exp(-rate * delta);

            velX = MathUtils.lerp(velX, targetVelX, blend);
            velY = MathUtils.lerp(velY, targetVelY, blend);

            if (!hasInput && velX * velX + velY * velY < 4f) {
                velX = 0f;
                velY = 0f;
            }

            x += velX * delta;
            y += velY * delta;
            if (tutorialListener != null && (Math.abs(velX) > 2f || Math.abs(velY) > 2f)) {
                float moved = (float) Math.sqrt(velX * velX + velY * velY) * delta;
                tutorialListener.onPlayerMoved(moved);
            }
        }

        x = MathUtils.clamp(x, 0f, arenaWidth - width);
        y = MathUtils.clamp(y, 0f, arenaHeight - height);
        updateBounds();

        // Update animation across 8 angles (jump/dodging, running, shooting, ready idle)
        if (directionalAnimation != null) {
            if (isDodgeRolling) {
                directionalAnimation.update(delta, rollDirX, rollDirY, rollDirX, rollDirY);
            } else {
                float aimDx = targetX - getCenterX();
                float aimDy = targetY - getCenterY();
                directionalAnimation.update(delta, velX, velY, aimDx, aimDy);
            }
        }

        if (hitFlashTimer > 0f) {
            hitFlashTimer -= delta;
        }
        if (redGridDamageTimer > 0f) {
            redGridDamageTimer -= delta;
        }

        weapon.update(delta);
        notifyDodgeChargeIfChanged();
    }

    public void handleShooting(BulletPool bulletPool) {
        // Aim directly at cursor position
        this.aimAngleRad = MathUtils.atan2(targetY - getCenterY(), targetX - getCenterX());

        float gunTipX = getCenterX() + MathUtils.cos(aimAngleRad) * (width * 0.6f);
        float gunTipY = getCenterY() + MathUtils.sin(aimAngleRad) * (height * 0.6f);
        boolean wasReady = weapon.getCooldownTimer() <= 0f;
        weapon.tryFire(gunTipX, gunTipY, aimAngleRad, shootJustPressed, shootHeld,
            bulletPool, arenaWidth, arenaHeight);
        if (wasReady && weapon.getCooldownTimer() > 0f) {
            if (directionalAnimation != null) {
                directionalAnimation.triggerShoot();
            }
            if (tutorialListener != null) {
                tutorialListener.onPlayerShot(getWeaponDisplayName());
            }
        }
    }

    public void takeDamage(float amount) {
        if (amount <= 0f || isDodgeRolling()) return; // Complete invincibility while dodge rolling!
        hp -= amount;
        hitFlashTimer = 0.15f;
        if (hp <= 0f) {
            hp = 0f;
        } else {
            AudioManager.getInstance().playPlayerHurtSound();
        }
        notifyLivesIfChanged();
    }

    public void applyRedGridDamage(float damagePerTick) {
        if (isDodgeRolling()) return; // Complete invincibility to grid hazard damage during dodge roll!
        if (redGridDamageTimer <= 0f) {
            takeDamage(damagePerTick);
            redGridDamageTimer = 0.45f;
        }
    }

    public void heal(float amount) {
        if (amount <= 0f) return;
        hp = Math.min(maxHp, hp + amount);
        notifyLivesIfChanged();
    }

    public void chooseSimpleWeapon() {
        this.weapon = new SimpleWeapon();
        this.weaponUpgraded = false;
        this.dotUpgradeOwned = false;
        if (hudListener != null) {
            hudListener.onWeaponChanged(getWeaponDisplayName(), getCaliberColorKey());
        }
        if (tutorialListener != null) {
            tutorialListener.onWeaponSwitched(getWeaponDisplayName());
        }
    }

    public void chooseShotgun() {
        this.weapon = new ShotgunWeapon();
        this.weapon.setDotUpgraded(this.dotUpgradeOwned);
        this.weaponUpgraded = true;
        if (hudListener != null) {
            hudListener.onWeaponChanged(getWeaponDisplayName(), getCaliberColorKey());
        }
        if (tutorialListener != null) {
            tutorialListener.onWeaponSwitched(getWeaponDisplayName());
        }
    }

    public void chooseSmg() {
        this.weapon = new SmgWeapon();
        this.weapon.setDotUpgraded(this.dotUpgradeOwned);
        this.weaponUpgraded = true;
        if (hudListener != null) {
            hudListener.onWeaponChanged(getWeaponDisplayName(), getCaliberColorKey());
        }
        if (tutorialListener != null) {
            tutorialListener.onWeaponSwitched(getWeaponDisplayName());
        }
    }

    public void unlockDotUpgrade() {
        this.dotUpgradeOwned = true;
        if (this.weapon instanceof ShotgunWeapon || this.weapon instanceof SmgWeapon) {
            this.weapon.setDotUpgraded(true);
        }
        if (hudListener != null) {
            hudListener.onWeaponChanged(getWeaponDisplayName(), getCaliberColorKey());
        }
    }

    public boolean isDotUpgradeOwned() {
        return dotUpgradeOwned;
    }

    public void upgradeCurrentWeaponLevel() {
        if (this.weapon != null) {
            this.weapon.upgradeLevel();
            if (hudListener != null) {
                hudListener.onWeaponChanged(getWeaponDisplayName(), getCaliberColorKey());
            }
        }
    }

    public void playDeathAnimation() {
        this.isDodgeRolling = false;
        this.velX = 0f;
        this.velY = 0f;
        if (directionalAnimation != null) {
            directionalAnimation.triggerDeath();
        }
    }

    public void updateDeathAnimation(float delta) {
        if (directionalAnimation != null) {
            directionalAnimation.update(delta, 0f, 0f, 0f, 0f);
        }
    }

    public float getSpriteRenderSize() {
        return directionalAnimation != null
            ? directionalAnimation.getDesiredRenderSize()
            : DEFAULT_SPRITE_RENDER_SIZE;
    }

    /**
     * SpriteBatch rendering for the animated sprite.
     * Incorporates invincibility shimmer, ghost trail afterimages,
     * and jump/dodge visual polish during dodge roll.
     */
    public void render(SpriteBatch batch) {
        if (directionalAnimation != null) {
            float renderSize = getSpriteRenderSize();
            float groundOffset = renderSize * 0.12f;
            float drawX = x + (width - renderSize) * 0.5f;
            float drawY = y + dropOffsetY - groundOffset;

            // Render ghost trail / afterimages during dodge roll
            if (isDodgeRolling) {
                for (int i = 0; i < TRAIL_COUNT; i++) {
                    if (trailAlpha[i] > 0.05f) {
                        batch.setColor(0.35f, 0.75f, 1f, trailAlpha[i]);
                        float gx = trailX[i] + (width - renderSize) * 0.5f;
                        float gy = trailY[i] - groundOffset;
                        directionalAnimation.draw(batch, gx, gy, renderSize, renderSize);
                    }
                }
            }

            float renderW = renderSize;
            float renderH = renderSize;

            if (isDodgeRolling) {
                float progress = Math.min(1f, rollTimer / ROLL_DURATION);
                float arc = MathUtils.sin(progress * MathUtils.PI);
                // Slight jump lift + cyan shimmer while Star Soldier plays its jump/dodge band
                drawY += arc * 8f;
                batch.setColor(0.70f, 0.90f, 1f, 0.95f);
            } else if (spawnTintActive) {
                batch.setColor(0.75f, 0.96f, 1.0f, 0.95f);
            } else if (hitFlashTimer > 0f) {
                batch.setColor(1f, 0.4f, 0.4f, 1f);
            } else {
                batch.setColor(Color.WHITE);
            }

            directionalAnimation.draw(batch, drawX, drawY, renderW, renderH);
            batch.setColor(Color.WHITE);
        }
    }

    /**
     * Fallback shape rendering if sprite batch is not active.
     */
    @Override
    public void render(ShapeRenderer shapeRenderer) {
        if (directionalAnimation != null) {
            return; // Already rendered via SpriteBatch
        }

        if (isDodgeRolling) {
            shapeRenderer.setColor(0.3f, 0.8f, 1f, 1f); // Cyan invincibility box
        } else if (hitFlashTimer > 0f) {
            shapeRenderer.setColor(1f, 0.4f, 0.4f, 1f);
        } else {
            shapeRenderer.setColor(0.12f, 0.75f, 0.3f, 1f);
        }
        shapeRenderer.rect(x, y, width, height);

        // Inner green box
        shapeRenderer.setColor(0.25f, 0.95f, 0.45f, 1f);
        shapeRenderer.rect(x + 4f, y + 4f, width - 8f, height - 8f);
    }

    public boolean isDead() {
        return hp <= 0f;
    }

    public float getHp() {
        return hp;
    }

    public float getMaxHp() {
        return maxHp;
    }

    public void setSpeedMultiplier(float speedMultiplier) {
        this.speedMultiplier = speedMultiplier;
    }

    public Weapon getWeapon() {
        return weapon;
    }

    public boolean isWeaponUpgraded() {
        return weaponUpgraded;
    }

    public DirectionalAnimation getDirectionalAnimation() {
        return directionalAnimation;
    }

    public float getAimAngleRad() {
        return aimAngleRad;
    }

    public float getTargetX() {
        return targetX;
    }

    public float getTargetY() {
        return targetY;
    }

    public boolean isDodgeRolling() {
        return isDodgeRolling;
    }

    public boolean isInvincible() {
        return isDodgeRolling;
    }

    public float getRollProgress() {
        return isDodgeRolling ? Math.min(1f, rollTimer / ROLL_DURATION) : 0f;
    }

    public float getRollCooldownTimer() {
        return rollCooldownTimer;
    }

    // Compatibility stubs
    public boolean isJumping() {
        return false;
    }

    public boolean isAirborne() {
        return isDodgeRolling;
    }

    public float getJumpZ() {
        return 0f;
    }

    public float getJumpTiles() {
        return ROLL_DISTANCE_TILES;
    }

    public float getSpaceHoldTimer() {
        return 0f;
    }

    public boolean isSpaceKeyDown() {
        return false;
    }

    public boolean isJumpCancelled() {
        return false;
    }

    @Override
    public void dispose() {
        if (directionalAnimation != null) {
            directionalAnimation.dispose();
            directionalAnimation = null;
        }
    }
}
