package com.ColorCaliber.frontend.entity;

import com.ColorCaliber.frontend.animation.EnemySpriteAnimation;
import com.ColorCaliber.frontend.animation.EnemySpriteAnimation.AnimState;
import com.ColorCaliber.frontend.animation.EnemySpriteAnimation.SpriteProfile;
import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.manager.GameManager;
import com.ColorCaliber.frontend.pool.BulletPool;
import com.ColorCaliber.frontend.pool.Poolable;
import com.ColorCaliber.frontend.state.boss.BossPhaseOneState;
import com.ColorCaliber.frontend.state.boss.BossPhaseState;
import com.ColorCaliber.frontend.state.boss.BossPhaseTwoEnragedState;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

/**
 * Pooled Enemy entity for ColorCaliber bullet-hell encounters.
 * Supports multi-animation directional sprites (Ziplock, Xtal, Omnidroid, Boss)
 * as well as scaled grid hitboxes and multi-phase mini-boss encounters.
 */
public class Enemy extends Entity implements Poolable {

    public enum EnemyType {
        SHOOTER,       // Enemy 1: Ziplock (1x grid)
        SPINNER,
        DASHER,
        BOSS,          // Level 5 Boss: Tung Tung Sahur (placeholder)
        ENEMY_TYPE_2,  // Enemy 2: Xtal (1x grid, burst shooter)
        ENEMY_TYPE_3,  // Enemy 3: Laser sniper (2x grid)
        OMNIDROID      // Enemy 4: Mini-boss (4x grid, 2 lives / second phase)
    }

    private enum LaserPhase {
        IDLE,
        AIMING,
        FIRING
    }

    private static final Color ENEMY_BULLET_RED = new Color(0.95f, 0.2f, 0.25f, 1f);
    private static final Color ENEMY_BULLET_PURPLE = new Color(0.85f, 0.30f, 1.0f, 1f);
    private static final Color ENEMY_BULLET_ORANGE = new Color(1.0f, 0.55f, 0.15f, 1f);
    private static final Color ENEMY_BULLET_GOLD = new Color(1.0f, 0.85f, 0.22f, 1f);

    private static final int CIRCLE_BULLET_COUNT = 12;
    private static final float BASE_SPRITE_SIZE = 82f;
    private static final float ENEMY_3_SPRITE_SIZE = 90f;
    private static final float OMNIDROID_SPRITE_SIZE = 196f;
    private static final float BOSS_SPRITE_SIZE = 172f;

    private static final int SINGLE_FIRE_FRAME = 4;
    private static final int[] XTAL_BURST_FRAMES = new int[] { 2, 5, 8 };

    private static final float LASER_AIM_DURATION = 1.0f;
    private static final float LASER_FIRE_DURATION = 0.35f;
    private static final float LASER_LENGTH = 1400f;
    private static final float LASER_HALF_WIDTH = 14f;
    private static final float LASER_DAMAGE = 3f; // 1.5 hearts (3 half-heart units)

    private EnemyType type;
    private float hp;
    private float maxHp;
    private int lives;
    private int maxLives;
    private int phase;
    private float speed;
    private float shootTimer;
    private float shootInterval;
    private float spiralAngleRad;
    private float hitFlashTimer;
    private float strafeDir;
    private float strafeTimer;
    private boolean active;
    private boolean dying;
    private boolean secondPhaseTransitioning;
    private boolean taunting;
    private EnemyEntranceState entranceState;
    private float dropOffsetY;
    private BossPhaseState bossPhaseState;
    private final DoTDebuffComponent dotDebuff = new DoTDebuffComponent();

    private EnemySpriteAnimation spriteAnimation;
    private float spriteRenderSize = BASE_SPRITE_SIZE;
    private boolean attackFiredThisAnim;
    private int burstShotsFired;
    private boolean nextShotIsCircular;
    private int bossAttackIndex;

    private LaserPhase laserPhase;
    private float laserTimer;
    private float laserAngleRad;
    private boolean laserDealtDamage;

    private float arenaWidth = 1200f;
    private float arenaHeight = 800f;

    public Enemy() {
        super(0, 0, 32f, 32f, new Color(0.92f, 0.18f, 0.22f, 1f));
        this.active = false;
        this.dying = false;
    }

    public void init(EnemyType type, float spawnX, float spawnY, int roundNumber,
                     float arenaWidth, float arenaHeight) {
        this.type = type;
        this.arenaWidth = arenaWidth;
        this.arenaHeight = arenaHeight;
        this.spiralAngleRad = 0f;
        this.hitFlashTimer = 0f;
        this.active = true;
        this.dying = false;
        this.secondPhaseTransitioning = false;
        this.taunting = false;
        this.entranceState = null;
        this.dropOffsetY = 0f;
        this.dotDebuff.reset();
        this.bossPhaseState = (type == EnemyType.BOSS) ? new BossPhaseOneState() : null;
        if (this.bossPhaseState != null) {
            this.bossPhaseState.enter(this);
        }
        this.attackFiredThisAnim = false;
        this.burstShotsFired = 0;
        this.nextShotIsCircular = false;
        this.bossAttackIndex = 0;

        this.width = 40f;
        this.height = 40f;
        this.spriteRenderSize = BASE_SPRITE_SIZE;
        this.maxHp = 200f;
        this.lives = 1;
        this.maxLives = 1;
        this.phase = 1;
        this.speed = 95f;
        this.shootInterval = 2.0f;
        this.strafeDir = MathUtils.randomBoolean() ? 1f : -1f;
        this.strafeTimer = MathUtils.random(1.5f, 3.0f);
        this.laserPhase = LaserPhase.IDLE;
        this.laserTimer = 0f;
        this.laserAngleRad = 0f;
        this.laserDealtDamage = false;

        SpriteProfile profile = resolveProfile(type);
        if (profile != null && EnemySpriteAnimation.isAvailable(profile)) {
            if (this.spriteAnimation == null) {
                this.spriteAnimation = new EnemySpriteAnimation(profile);
            } else {
                this.spriteAnimation.setProfile(profile);
            }
        } else if (this.spriteAnimation != null) {
            this.spriteAnimation = null;
        }

        if (type == EnemyType.ENEMY_TYPE_2) {
            this.shootInterval = 2.3f;
            this.color.set(0.78f, 0.22f, 0.92f, 1f);
        } else if (type == EnemyType.ENEMY_TYPE_3) {
            // 2 grid big
            this.width = 64f;
            this.height = 64f;
            this.spriteRenderSize = ENEMY_3_SPRITE_SIZE;
            this.maxHp = 280f;
            this.shootInterval = 3.2f;
            this.speed = 80f;
            this.color.set(0.98f, 0.52f, 0.12f, 1f);
        } else if (type == EnemyType.OMNIDROID) {
            // Mini-boss: 4 grid big, 2 lives (with second phase)
            this.width = 128f;
            this.height = 128f;
            this.spriteRenderSize = OMNIDROID_SPRITE_SIZE;
            this.maxHp = 420f;
            this.lives = 2;
            this.maxLives = 2;
            this.speed = 85f;
            this.shootInterval = 2.1f;
            this.color.set(0.45f, 0.48f, 0.55f, 1f);
        } else if (type == EnemyType.BOSS) {
            // Level 5 Boss (Iron Man Phase 1 / Hulkbuster Phase 2)
            this.width = 96f;
            this.height = 96f;
            this.spriteRenderSize = BOSS_SPRITE_SIZE;
            this.maxHp = 4800f;
            this.speed = 92f;
            this.shootInterval = 1.45f;
            this.color.set(0.76f, 0.45f, 0.18f, 1f);
        } else {
            // Enemy 1 (Ziplock)
            this.color.set(0.92f, 0.18f, 0.22f, 1f);
        }

        this.hp = this.maxHp;
        this.shootTimer = MathUtils.random(0.6f, shootInterval);
        this.x = MathUtils.clamp(spawnX, 0f, arenaWidth - width);
        this.y = MathUtils.clamp(spawnY, 0f, arenaHeight - height);
        updateBounds();
    }

    private static SpriteProfile resolveProfile(EnemyType type) {
        if (type == null) {
            return null;
        }
        switch (type) {
            case SHOOTER:
                return SpriteProfile.ZIPLOCK;
            case ENEMY_TYPE_2:
                return SpriteProfile.XTAL;
            case ENEMY_TYPE_3:
                return SpriteProfile.ENEMY_3;
            case OMNIDROID:
                return SpriteProfile.OMNIDROID;
            case BOSS:
                return SpriteProfile.IRON_MAN_BOSS;
            default:
                return null;
        }
    }

    @Override
    public void update(float delta) {
    }

    public void updateAI(float delta, Player player, BulletPool bulletPool) {
        if (!active) return;

        if (dying) {
            if (spriteAnimation != null) {
                spriteAnimation.update(delta);
                if (spriteAnimation.isCurrentAnimationFinished()) {
                    dying = false;
                    active = false;
                }
            } else {
                dying = false;
                active = false;
            }
            return;
        }

        if (hitFlashTimer > 0f) {
            hitFlashTimer -= delta;
        }

        dotDebuff.update(delta, this);
        if (!active || dying) {
            return;
        }

        if (entranceState != null) {
            entranceState.update(this, delta, player);
            return;
        }

        if (secondPhaseTransitioning) {
            if (spriteAnimation != null) {
                spriteAnimation.update(delta);
                if (spriteAnimation.isCurrentAnimationFinished()) {
                    completeSecondPhaseTransition();
                }
            } else {
                completeSecondPhaseTransition();
            }
            return;
        }

        strafeTimer -= delta;
        if (strafeTimer <= 0f) {
            strafeDir = -strafeDir;
            strafeTimer = MathUtils.random(1.5f, 3.0f);
        }

        float dx = player.getCenterX() - getCenterX();
        float dy = player.getCenterY() - getCenterY();
        float dist = (float) Math.sqrt(dx * dx + dy * dy);

        boolean hasAnimatedSprite = usesSprite();
        boolean isAnimatedShooting = hasAnimatedSprite
            && spriteAnimation.getState() == AnimState.SHOOTING
            && spriteAnimation.hasDedicatedState(AnimState.SHOOTING);
        boolean isLaserLocked = (type == EnemyType.ENEMY_TYPE_3 && laserPhase == LaserPhase.FIRING);
        boolean isBossPhase2 = (type == EnemyType.BOSS && phase >= 2);
        boolean isBossSpecial = (type == EnemyType.BOSS && hasAnimatedSprite
            && (spriteAnimation.getState() == AnimState.ALT_SHOOTING || spriteAnimation.getState() == AnimState.SPECIAL_ACTION));

        float lastMoveX = 0f;
        float lastMoveY = 0f;

        if (!isLaserLocked && !isAnimatedShooting && !isBossPhase2 && !isBossSpecial && dist > 0.001f) {
            float dirX = dx / dist;
            float dirY = dy / dist;
            float perpX = -dirY * strafeDir;
            float perpY = dirX * strafeDir;

            float preferredOuter = (type == EnemyType.OMNIDROID || type == EnemyType.BOSS) ? 240f : 200f;
            float preferredInner = (type == EnemyType.OMNIDROID || type == EnemyType.BOSS) ? 140f : 120f;

            float moveX;
            float moveY;
            if (dist > preferredOuter) {
                moveX = dirX * 0.85f + perpX * 0.35f;
                moveY = dirY * 0.85f + perpY * 0.35f;
            } else if (dist < preferredInner) {
                moveX = -dirX * 0.65f + perpX * 0.75f;
                moveY = -dirY * 0.65f + perpY * 0.75f;
            } else {
                moveX = perpX;
                moveY = perpY;
            }

            float moveLen = (float) Math.sqrt(moveX * moveX + moveY * moveY);
            if (moveLen > 0.001f) {
                lastMoveX = moveX / moveLen;
                lastMoveY = moveY / moveLen;
                x += lastMoveX * speed * delta;
                y += lastMoveY * speed * delta;
            }
        }

        x = MathUtils.clamp(x, 0f, arenaWidth - width);
        y = MathUtils.clamp(y, 0f, arenaHeight - height);
        updateBounds();

        if (type == EnemyType.BOSS && bossPhaseState != null) {
            if (bossPhaseState.getPhaseNumber() == 1 && hp <= maxHp * 0.5f) {
                bossPhaseState = new BossPhaseTwoEnragedState();
                phase = 2;
                speed = 115f;
                bossPhaseState.enter(this);
            }
            if (hasAnimatedSprite && bossPhaseState.getPhaseNumber() == 1 && spriteAnimation.getState() == AnimState.RUNNING) {
                if (Math.abs(lastMoveX) > 0.001f || Math.abs(lastMoveY) > 0.001f) {
                    spriteAnimation.setFacingFromVector(lastMoveX, lastMoveY);
                } else {
                    spriteAnimation.setFacingFromVector(dx, dy);
                }
            }
            bossPhaseState.update(this, delta, player, bulletPool, arenaWidth, arenaHeight, GameManager.getInstance());
        } else if (type == EnemyType.ENEMY_TYPE_3) {
            updateLaserAttack(delta, player, dx, dy, lastMoveX, lastMoveY);
        } else if (hasAnimatedSprite && spriteAnimation.hasDedicatedState(AnimState.SHOOTING)) {
            updateAnimatedCombat(delta, player, bulletPool, dx, dy, lastMoveX, lastMoveY);
        } else {
            if (hasAnimatedSprite) {
                if (Math.abs(lastMoveX) > 0.001f || Math.abs(lastMoveY) > 0.001f) {
                    spriteAnimation.setFacingFromVector(lastMoveX, lastMoveY);
                } else {
                    spriteAnimation.setFacingFromVector(dx, dy);
                }
                spriteAnimation.update(delta);
            }
            shootTimer -= delta;
            if (shootTimer <= 0f) {
                firePattern(player, bulletPool);
                shootTimer = shootInterval;
            }
        }
    }

    private void completeSecondPhaseTransition() {
        secondPhaseTransitioning = false;
        phase = 2;
        hp = maxHp;
        speed = 118f;
        shootInterval = 1.65f;
        shootTimer = 0.6f;
        if (spriteAnimation != null) {
            spriteAnimation.playState(AnimState.RUNNING);
        }
    }

    private void updateAnimatedCombat(float delta, Player player, BulletPool bulletPool,
                                      float toPlayerX, float toPlayerY,
                                      float moveX, float moveY) {
        AnimState animState = spriteAnimation.getState();

        if (animState == AnimState.SHOOTING) {
            spriteAnimation.setFacingFromVector(toPlayerX, toPlayerY);
            spriteAnimation.update(delta);

            int frameIdx = spriteAnimation.getCurrentFrameIndex();
            if (type == EnemyType.ENEMY_TYPE_2) {
                if (nextShotIsCircular) {
                    if (!attackFiredThisAnim && frameIdx >= SINGLE_FIRE_FRAME) {
                        fireCircularPattern(bulletPool);
                        attackFiredThisAnim = true;
                    }
                } else {
                    while (burstShotsFired < XTAL_BURST_FRAMES.length
                        && frameIdx >= XTAL_BURST_FRAMES[burstShotsFired]) {
                        fireAimedBurstVolley(player, bulletPool, burstShotsFired);
                        burstShotsFired++;
                    }
                }
            } else if (!attackFiredThisAnim && frameIdx >= SINGLE_FIRE_FRAME) {
                firePattern(player, bulletPool);
                attackFiredThisAnim = true;
            }

            if (spriteAnimation.isCurrentAnimationFinished()) {
                spriteAnimation.playState(AnimState.RUNNING);
                if (type == EnemyType.ENEMY_TYPE_2) {
                    nextShotIsCircular = !nextShotIsCircular;
                }
                shootTimer = shootInterval;
            }
        } else {
            if (Math.abs(moveX) > 0.001f || Math.abs(moveY) > 0.001f) {
                spriteAnimation.setFacingFromVector(moveX, moveY);
            } else {
                spriteAnimation.setFacingFromVector(toPlayerX, toPlayerY);
            }
            spriteAnimation.update(delta);

            shootTimer -= delta;
            if (shootTimer <= 0f) {
                spriteAnimation.setFacingFromVector(toPlayerX, toPlayerY);
                attackFiredThisAnim = false;
                burstShotsFired = 0;
                spriteAnimation.playState(AnimState.SHOOTING);
            }
        }
    }

    public void startDropEntrance(float startHeight, float durationSeconds, Runnable onTouchdown) {
        if (!active || dying) {
            return;
        }
        if (this.entranceState != null) {
            this.entranceState.exit(this);
        }
        this.taunting = false;
        this.laserPhase = LaserPhase.IDLE;
        this.entranceState = new EnemyDropInState(startHeight, durationSeconds, onTouchdown);
        this.entranceState.enter(this);
    }

    public void enterEntranceTaunt() {
        if (!active || dying) {
            return;
        }
        if (this.entranceState != null) {
            this.entranceState.exit(this);
        }
        this.taunting = true;
        this.entranceState = new EnemyEntranceTauntState();
        this.entranceState.enter(this);
    }

    public void exitEntranceState() {
        if (this.entranceState != null) {
            this.entranceState.exit(this);
            this.entranceState = null;
        }
        this.dropOffsetY = 0f;
        this.taunting = false;
        this.shootTimer = MathUtils.random(0.75f, Math.max(0.9f, shootInterval));
    }

    public boolean isInEntrance() {
        return entranceState != null;
    }

    public boolean isDropping() {
        return entranceState instanceof EnemyDropInState;
    }

    public boolean isEntranceTaunting() {
        return entranceState instanceof EnemyEntranceTauntState;
    }

    public boolean isInvulnerable() {
        return dying || secondPhaseTransitioning || taunting || entranceState != null;
    }

    public float getDropOffsetY() {
        return dropOffsetY;
    }

    public void setDropOffsetY(float dropOffsetY) {
        this.dropOffsetY = Math.max(0f, dropOffsetY);
    }

    public EnemySpriteAnimation getSpriteAnimation() {
        return spriteAnimation;
    }

    /**
     * Switches this enemy into post-player-death state (taunting/celebrating if supported).
     */
    public void onPlayerDied() {
        if (!active || dying) {
            return;
        }
        this.entranceState = null;
        this.dropOffsetY = 0f;
        taunting = true;
        secondPhaseTransitioning = false;
        laserPhase = LaserPhase.IDLE;
        hitFlashTimer = 0f;

        if (spriteAnimation != null) {
            spriteAnimation.setFacing(EnemySpriteAnimation.Direction.DOWN);
            if (spriteAnimation.hasDedicatedState(AnimState.TAUNTING)) {
                spriteAnimation.playState(AnimState.TAUNTING);
            } else {
                spriteAnimation.playState(AnimState.RUNNING);
            }
        }
    }

    /**
     * Updates animations during the post-death showcase (taunting or finishing death anim).
     */
    public void updatePostPlayerDeath(float delta) {
        if (!active) {
            return;
        }
        if (dying) {
            if (spriteAnimation != null) {
                spriteAnimation.update(delta);
                if (spriteAnimation.isCurrentAnimationFinished()) {
                    dying = false;
                    active = false;
                }
            } else {
                dying = false;
                active = false;
            }
            return;
        }
        if (spriteAnimation != null) {
            spriteAnimation.update(delta);
        }
    }

    private void updateLaserAttack(float delta, Player player,
                                   float toPlayerX, float toPlayerY,
                                   float moveX, float moveY) {
        if (laserPhase == LaserPhase.IDLE) {
            if (spriteAnimation != null) {
                if (spriteAnimation.getState() != AnimState.RUNNING) {
                    spriteAnimation.playState(AnimState.RUNNING);
                }
                if (Math.abs(moveX) > 0.001f || Math.abs(moveY) > 0.001f) {
                    spriteAnimation.setFacingFromVector(moveX, moveY);
                } else {
                    spriteAnimation.setFacingFromVector(toPlayerX, toPlayerY);
                }
                spriteAnimation.update(delta);
            }
            shootTimer -= delta;
            if (shootTimer <= 0f) {
                laserAngleRad = MathUtils.atan2(player.getCenterY() - getCenterY(), player.getCenterX() - getCenterX());
                laserPhase = LaserPhase.AIMING;
                laserTimer = LASER_AIM_DURATION;
                laserDealtDamage = false;
                AudioManager.getInstance().playEnemy3ChargeSound();
                if (spriteAnimation != null) {
                    spriteAnimation.setFacingFromVector(MathUtils.cos(laserAngleRad), MathUtils.sin(laserAngleRad));
                    spriteAnimation.playState(AnimState.SHOOTING);
                }
            }
        } else if (laserPhase == LaserPhase.AIMING) {
            if (spriteAnimation != null) {
                spriteAnimation.setFacingFromVector(MathUtils.cos(laserAngleRad), MathUtils.sin(laserAngleRad));
                spriteAnimation.update(delta * 0.5f);
            }
            laserTimer -= delta;
            if (laserTimer <= 0f) {
                laserPhase = LaserPhase.FIRING;
                laserTimer = LASER_FIRE_DURATION;
                laserDealtDamage = false;
                AudioManager.getInstance().playEnemy3LaserSound();
                if (spriteAnimation != null) {
                    spriteAnimation.playState(AnimState.SHOOTING);
                }
            }
        } else if (laserPhase == LaserPhase.FIRING) {
            if (spriteAnimation != null) {
                spriteAnimation.setFacingFromVector(MathUtils.cos(laserAngleRad), MathUtils.sin(laserAngleRad));
                spriteAnimation.update(delta * 1.4f);
            }
            if (!laserDealtDamage && !player.isDodgeRolling() && isPlayerHitByLaser(player)) {
                player.takeDamage(LASER_DAMAGE);
                laserDealtDamage = true;
            }
            laserTimer -= delta;
            if (laserTimer <= 0f) {
                laserPhase = LaserPhase.IDLE;
                shootTimer = shootInterval;
                if (spriteAnimation != null) {
                    spriteAnimation.playState(AnimState.RUNNING);
                }
            }
        }
    }

    private boolean isPlayerHitByLaser(Player player) {
        float startX = getCenterX();
        float startY = getCenterY();
        float dirX = MathUtils.cos(laserAngleRad);
        float dirY = MathUtils.sin(laserAngleRad);

        float toPlayerX = player.getCenterX() - startX;
        float toPlayerY = player.getCenterY() - startY;
        float proj = toPlayerX * dirX + toPlayerY * dirY;
        if (proj < 0f || proj > LASER_LENGTH) {
            return false;
        }

        float closestX = startX + dirX * proj;
        float closestY = startY + dirY * proj;
        float diffX = player.getCenterX() - closestX;
        float diffY = player.getCenterY() - closestY;
        float hitRadius = LASER_HALF_WIDTH + player.getWidth() * 0.4f;
        return (diffX * diffX + diffY * diffY) <= (hitRadius * hitRadius);
    }

    private void fireCircularPattern(BulletPool bulletPool) {
        AudioManager.getInstance().playEnemy2CircleSound();
        float cx = getCenterX();
        float cy = getCenterY();
        float angleStep = MathUtils.PI2 / CIRCLE_BULLET_COUNT;
        for (int i = 0; i < CIRCLE_BULLET_COUNT; i++) {
            float angle = spiralAngleRad + i * angleStep;
            bulletPool.spawnBullet(cx, cy, 9f, angle, 195f, 16f,
                false, ENEMY_BULLET_PURPLE, BulletStyle.ENEMY_TYPE_2, arenaWidth, arenaHeight);
        }
        spiralAngleRad += angleStep * 0.5f;
    }

    private void fireAimedBurstVolley(Player player, BulletPool bulletPool, int burstIndex) {
        AudioManager.getInstance().playEnemy2BurstSound();
        float cx = getCenterX();
        float cy = getCenterY();
        float baseAngle = MathUtils.atan2(player.getCenterY() - cy, player.getCenterX() - cx);
        float spread = 8f * MathUtils.degreesToRadians;
        // Rapid 3-shot burst: center shot + flanking shots on final beat of burst
        if (burstIndex == 1) {
            for (int i = -1; i <= 1; i++) {
                bulletPool.spawnBullet(cx, cy, 9f, baseAngle + i * spread, 245f, 14f,
                    false, ENEMY_BULLET_PURPLE, BulletStyle.ENEMY_TYPE_2, arenaWidth, arenaHeight);
            }
        } else {
            bulletPool.spawnBullet(cx, cy, 9.5f, baseAngle, 255f, 15f,
                false, ENEMY_BULLET_PURPLE, BulletStyle.ENEMY_TYPE_2, arenaWidth, arenaHeight);
        }
    }

    private void fireOmnidroidPattern(Player player, BulletPool bulletPool) {
        AudioManager.getInstance().playEnemy4ShootSound();
        float cx = getCenterX();
        float cy = getCenterY();
        float baseAngle = MathUtils.atan2(player.getCenterY() - cy, player.getCenterX() - cx);

        int fanCount = (phase >= 2) ? 7 : 5;
        int half = fanCount / 2;
        float spread = 11f * MathUtils.degreesToRadians;
        for (int i = -half; i <= half; i++) {
            bulletPool.spawnBullet(cx, cy, 11f, baseAngle + i * spread, phase >= 2 ? 250f : 225f, 18f,
                false, ENEMY_BULLET_ORANGE, BulletStyle.ENEMY_MINIBOSS, arenaWidth, arenaHeight);
        }

        if (phase >= 2) {
            int ringCount = 10;
            float ringStep = MathUtils.PI2 / ringCount;
            for (int i = 0; i < ringCount; i++) {
                bulletPool.spawnBullet(cx, cy, 9.5f, spiralAngleRad + i * ringStep, 185f, 15f,
                    false, ENEMY_BULLET_RED, BulletStyle.ENEMY_MINIBOSS, arenaWidth, arenaHeight);
            }
            spiralAngleRad += ringStep * 0.5f;
        }
    }

    private void fireBossPattern(Player player, BulletPool bulletPool) {
        float cx = getCenterX();
        float cy = getCenterY();
        float baseAngle = MathUtils.atan2(player.getCenterY() - cy, player.getCenterX() - cx);

        int mode = bossAttackIndex % 3;
        bossAttackIndex++;

        if (mode == 0) {
            int ringCount = 16;
            float step = MathUtils.PI2 / ringCount;
            for (int i = 0; i < ringCount; i++) {
                bulletPool.spawnBullet(cx, cy, 10.5f, spiralAngleRad + i * step, 210f, 18f,
                    false, ENEMY_BULLET_GOLD, BulletStyle.ENEMY_BOSS_ORB, arenaWidth, arenaHeight);
            }
            spiralAngleRad += step * 0.5f;
        } else if (mode == 1) {
            float spread = 10f * MathUtils.degreesToRadians;
            for (int i = -3; i <= 3; i++) {
                bulletPool.spawnBullet(cx, cy, 11f, baseAngle + i * spread, 265f, 20f,
                    false, ENEMY_BULLET_ORANGE, BulletStyle.ENEMY_BOSS, arenaWidth, arenaHeight);
            }
        } else {
            int spiralArms = 6;
            float step = MathUtils.PI2 / spiralArms;
            for (int i = 0; i < spiralArms; i++) {
                bulletPool.spawnBullet(cx, cy, 10f, baseAngle + spiralAngleRad + i * step, 235f, 18f,
                    false, ENEMY_BULLET_RED, BulletStyle.ENEMY_BOSS_ORB, arenaWidth, arenaHeight);
            }
            spiralAngleRad += 0.35f;
        }
    }

    private void firePattern(Player player, BulletPool bulletPool) {
        if (type == EnemyType.ENEMY_TYPE_2) {
            fireCircularPattern(bulletPool);
        } else if (type == EnemyType.OMNIDROID) {
            fireOmnidroidPattern(player, bulletPool);
        } else if (type == EnemyType.BOSS) {
            fireBossPattern(player, bulletPool);
        } else {
            AudioManager.getInstance().playEnemy1ShootSound();
            float cx = getCenterX();
            float cy = getCenterY();
            float angleToPlayer = MathUtils.atan2(player.getCenterY() - cy, player.getCenterX() - cx);
            bulletPool.spawnBullet(cx, cy, 10f, angleToPlayer, 220f, 20f,
                false, ENEMY_BULLET_RED, BulletStyle.ENEMY_BASIC, arenaWidth, arenaHeight);
        }
    }

    public void applyDoT(float dps, float durationSeconds) {
        if (!active || isInvulnerable()) {
            return;
        }
        dotDebuff.apply(dps, durationSeconds);
    }

    public void applyDoTDamage(float damage) {
        takeDamage(damage);
    }

    public void takeDamage(float damage) {
        if (!active || isInvulnerable()) return;
        hp -= damage;
        hitFlashTimer = 0.1f;
        if (hp <= 0f) {
            hp = 0f;
            if (lives > 1) {
                lives--;
                secondPhaseTransitioning = true;
                hitFlashTimer = 0f;
                AudioManager.getInstance().playEnemy4Phase2Sound();
                if (spriteAnimation != null && spriteAnimation.hasDedicatedState(AnimState.SECOND_PHASE)) {
                    spriteAnimation.playState(AnimState.SECOND_PHASE);
                } else {
                    completeSecondPhaseTransition();
                }
                return;
            }

            lives = 0;
            AudioManager.getInstance().playEnemyDeathSound();
            if (usesSprite()) {
                dying = true;
                hitFlashTimer = 0f;
                spriteAnimation.playState(AnimState.DEATH);
            } else {
                active = false;
            }
        } else {
            AudioManager.getInstance().playEnemyHitSound();
        }
    }

    public boolean usesSprite() {
        return spriteAnimation != null;
    }

    public void render(SpriteBatch batch) {
        if (!active || !usesSprite()) return;

        float drawW = spriteRenderSize;
        float drawH = spriteRenderSize;

        if (dying) {
            float progress = spriteAnimation.getCurrentAnimationProgress();
            float alpha = progress > 0.7f
                ? MathUtils.clamp(1f - (progress - 0.7f) / 0.3f, 0f, 1f)
                : 1f;
            if (!spriteAnimation.hasDedicatedState(AnimState.DEATH)) {
                float shrink = 1f - 0.35f * progress;
                drawW *= shrink;
                drawH *= shrink;
                alpha = 1f - progress;
            }
            batch.setColor(1f, 1f, 1f, alpha);
        } else if (isDropping()) {
            batch.setColor(0.75f, 0.96f, 1.0f, 0.95f);
        } else if (secondPhaseTransitioning) {
            batch.setColor(1f, 0.72f, 0.25f, 1f);
        } else if (hitFlashTimer > 0f) {
            batch.setColor(1f, 0.45f, 0.45f, 1f);
        } else if ((type == EnemyType.OMNIDROID || type == EnemyType.BOSS) && phase >= 2) {
            batch.setColor(1f, 0.62f, 0.62f, 1f);
        } else {
            batch.setColor(Color.WHITE);
        }

        float drawX = x + (width - drawW) * 0.5f;
        float drawY = y + dropOffsetY - (drawH * 0.06f);
        spriteAnimation.draw(batch, drawX, drawY, drawW, drawH);
        batch.setColor(Color.WHITE);
        dotDebuff.renderPopups(batch);
    }

    @Override
    public void render(ShapeRenderer shapeRenderer) {
        if (!active) return;

        if (type == EnemyType.ENEMY_TYPE_3 && laserPhase != LaserPhase.IDLE && !dying && !taunting) {
            float startX = getCenterX();
            float startY = getCenterY();
            float endX = startX + MathUtils.cos(laserAngleRad) * LASER_LENGTH;
            float endY = startY + MathUtils.sin(laserAngleRad) * LASER_LENGTH;

            if (laserPhase == LaserPhase.AIMING) {
                float progress = 1f - MathUtils.clamp(laserTimer / LASER_AIM_DURATION, 0f, 1f);
                float alpha = 0.35f + 0.55f * progress;
                shapeRenderer.setColor(1f, 0.85f - 0.55f * progress, 0.15f, alpha);
                shapeRenderer.rectLine(startX, startY, endX, endY, 3f + progress * 2f);
            } else if (laserPhase == LaserPhase.FIRING) {
                shapeRenderer.setColor(1f, 0.22f, 0.12f, 0.9f);
                shapeRenderer.rectLine(startX, startY, endX, endY, LASER_HALF_WIDTH * 2f);
                shapeRenderer.setColor(1f, 0.96f, 0.72f, 1f);
                shapeRenderer.rectLine(startX, startY, endX, endY, LASER_HALF_WIDTH * 0.8f);
            }
        }

        if (type == EnemyType.BOSS && bossPhaseState != null && !dying && !taunting) {
            bossPhaseState.renderBeam(this, shapeRenderer);
        }

        if (!dying) {
            dotDebuff.renderEmbers(shapeRenderer);
        }

        if (usesSprite()) {
            float shadowAlpha = 0.38f;
            float shadowScale = 1f;
            if (dying) {
                shadowAlpha *= (1f - spriteAnimation.getCurrentAnimationProgress());
            } else if (dropOffsetY > 0f) {
                float heightRatio = MathUtils.clamp(dropOffsetY / 520f, 0f, 1f);
                shadowScale = MathUtils.lerp(1.0f, 0.35f, heightRatio);
                shadowAlpha *= MathUtils.lerp(1.0f, 0.35f, heightRatio);
            }
            if (shadowAlpha > 0.01f) {
                float shadowW = width * 1.15f * shadowScale;
                float shadowH = height * 0.40f * shadowScale;
                shapeRenderer.setColor(0f, 0f, 0f, shadowAlpha);
                shapeRenderer.ellipse(
                    getCenterX() - shadowW * 0.5f,
                    y + 2f - shadowH * 0.5f,
                    shadowW,
                    shadowH
                );
            }

            if (!dying && !taunting && !isInEntrance()) {
                float barOffsetRatio = (type == EnemyType.OMNIDROID || type == EnemyType.BOSS)
                    ? 0.84f
                    : (type == EnemyType.ENEMY_TYPE_3 ? 0.80f : 0.76f);
                renderHealthBar(shapeRenderer, y + spriteRenderSize * barOffsetRatio + 4f);
            }
            return;
        }

        if (hitFlashTimer > 0f) {
            shapeRenderer.setColor(1f, 0.7f, 0.7f, 1f);
        } else {
            shapeRenderer.setColor(color);
        }
        shapeRenderer.rect(x, y + dropOffsetY, width, height);

        shapeRenderer.setColor(color.r * 0.7f, color.g * 0.6f, color.b * 0.65f, 1f);
        shapeRenderer.rect(x + 4f, y + dropOffsetY + 4f, width - 8f, height - 8f);

        if (!taunting && !isInEntrance()) {
            renderHealthBar(shapeRenderer, y + height + 6f);
        }
    }

    private void renderHealthBar(ShapeRenderer shapeRenderer, float barY) {
        float barWidth = Math.max(width + 8f, 44f);
        float barHeight = (type == EnemyType.OMNIDROID || type == EnemyType.BOSS) ? 8f : 5f;
        float barX = getCenterX() - barWidth * 0.5f;
        float hpRatio = maxHp > 0f ? MathUtils.clamp(hp / maxHp, 0f, 1f) : 0f;

        shapeRenderer.setColor(0.12f, 0.12f, 0.15f, 0.9f);
        shapeRenderer.rect(barX - 1f, barY - 1f, barWidth + 2f, barHeight + 2f);

        shapeRenderer.setColor(0.3f, 0.08f, 0.08f, 1f);
        shapeRenderer.rect(barX, barY, barWidth, barHeight);

        shapeRenderer.setColor(1f - hpRatio * 0.65f, 0.2f + hpRatio * 0.7f, 0.2f, 1f);
        shapeRenderer.rect(barX, barY, barWidth * hpRatio, barHeight);

        if (maxLives > 1) {
            float pipSize = 8f;
            float pipGap = 5f;
            float pipsY = barY + barHeight + 4f;
            for (int i = 0; i < maxLives; i++) {
                float pipX = barX + i * (pipSize + pipGap);
                shapeRenderer.setColor(0.10f, 0.10f, 0.14f, 0.95f);
                shapeRenderer.rect(pipX - 1f, pipsY - 1f, pipSize + 2f, pipSize + 2f);
                if (i < lives) {
                    shapeRenderer.setColor(1f, 0.82f, 0.22f, 1f);
                } else {
                    shapeRenderer.setColor(0.28f, 0.16f, 0.18f, 0.8f);
                }
                shapeRenderer.rect(pipX, pipsY, pipSize, pipSize);
            }
        }
    }

    @Override
    public void reset() {
        this.x = -200f;
        this.y = -200f;
        this.hp = 0f;
        this.maxHp = 1f;
        this.lives = 1;
        this.maxLives = 1;
        this.phase = 1;
        this.shootTimer = 0f;
        this.hitFlashTimer = 0f;
        this.dying = false;
        this.secondPhaseTransitioning = false;
        this.taunting = false;
        this.entranceState = null;
        this.dropOffsetY = 0f;
        this.bossPhaseState = null;
        this.dotDebuff.reset();
        this.attackFiredThisAnim = false;
        this.burstShotsFired = 0;
        this.nextShotIsCircular = false;
        this.bossAttackIndex = 0;
        this.laserPhase = LaserPhase.IDLE;
        this.laserTimer = 0f;
        this.laserDealtDamage = false;
        if (this.spriteAnimation != null) {
            this.spriteAnimation.reset();
        }
        updateBounds();
    }

    @Override
    public boolean isActive() {
        return active;
    }

    @Override
    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isDying() {
        return dying;
    }

    public EnemyType getType() {
        return type;
    }

    public float getHp() {
        return hp;
    }

    public float getMaxHp() {
        return maxHp;
    }
}
