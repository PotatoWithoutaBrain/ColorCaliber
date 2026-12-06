package com.ColorCaliber.frontend.state.tutorial;

import com.ColorCaliber.frontend.entity.Bullet;
import com.ColorCaliber.frontend.entity.Enemy;
import com.ColorCaliber.frontend.entity.Player;
import com.ColorCaliber.frontend.grid.ColourGridArena;
import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.manager.GameManager;
import com.ColorCaliber.frontend.state.GameState;
import com.ColorCaliber.frontend.state.pacing.EnemyDropEffect;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector3;

import java.util.ArrayList;
import java.util.List;

/**
 * Top-level {@link GameState} orchestrating the post-cutscene slow synthwave player spawn
 * and the interactive 6-step mechanics tutorial before transitioning cleanly to Level 1.
 */
public class TutorialState implements GameState, TutorialEventListener {

    private static final float SKIP_INPUT_GUARD_SECONDS = 0.35f;

    private final GameManager gameManager;
    private final String postTutorialNotice;
    private final List<TutorialWaypoint> waypoints = new ArrayList<TutorialWaypoint>();
    private final List<TutorialDiamond> diamonds = new ArrayList<TutorialDiamond>();

    private TutorialStepState currentStep;
    private TutorialDummy targetDummy;
    private EnemyDropEffect playerSpawnEffect;
    private float elapsedTime;
    private boolean finished;

    public TutorialState(GameManager gameManager) {
        this(gameManager, null);
    }

    public TutorialState(GameManager gameManager, String postTutorialNotice) {
        this.gameManager = gameManager;
        this.postTutorialNotice = postTutorialNotice;
    }

    @Override
    public void enter() {
        this.elapsedTime = 0f;
        this.finished = false;
        this.waypoints.clear();
        this.diamonds.clear();
        this.targetDummy = null;
        this.playerSpawnEffect = null;

        gameManager.getBulletPool().freeAll();
        gameManager.getEnemyPool().freeAll();
        gameManager.getLevelPacingController().reset();
        gameManager.setCameraShakeIntensity(0f);

        ColourGridArena arena = gameManager.getGridArena();
        arena.getDotMatrixWalls().reset();
        arena.preparePatternForIntro(1, GameManager.ARENA_WIDTH * 0.5f, 200f);
        arena.revealAllImmediately();

        Player player = gameManager.getPlayer();
        player.setTutorialListener(this);

        gameManager.getHudFacade().resetForCombat();
        gameManager.getHudListener().onLivesChanged(Player.MAX_LIVES, Player.MAX_LIVES);
        gameManager.getHudListener().onDodgeChargeChanged(1f);
        gameManager.getHudListener().onDiamondsChanged(0);
        gameManager.getHudListener().onScoreChanged(0);
        gameManager.getHudListener().onWeaponChanged(player.getWeaponDisplayName(), player.getCaliberColorKey());
        gameManager.getHudListener().onWaveInfoChanged(0, GameManager.MAX_ROUNDS, 1, 6);
        gameManager.updateWaveCountdownText("TUTORIAL");

        AudioManager.getInstance().playLevelMusic(1);
        setStepState(new PlayerSlowSpawnState());
    }

    public void setStepState(TutorialStepState nextStep) {
        if (currentStep != null) {
            currentStep.exit(this);
        }
        this.currentStep = nextStep;
        if (currentStep != null) {
            currentStep.enter(this);
        }
    }

    @Override
    public void handleInput(Vector3 mouseWorldPos) {
        if (finished) {
            return;
        }
        if (elapsedTime >= SKIP_INPUT_GUARD_SECONDS && Gdx.input != null) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)
                    || Gdx.input.isKeyJustPressed(Input.Keys.TAB)) {
                finishTutorialAndStartLevel1();
                return;
            }
        }

        float moveX = 0f;
        float moveY = 0f;
        boolean allowMove = currentStep == null || currentStep.allowPlayerMovement();
        boolean allowShoot = currentStep == null || currentStep.allowPlayerShooting();
        boolean allowDash = currentStep == null || currentStep.allowPlayerDash();

        if (allowMove && Gdx.input != null) {
            if (Gdx.input.isKeyPressed(Input.Keys.A) || Gdx.input.isKeyPressed(Input.Keys.LEFT)) moveX -= 1f;
            if (Gdx.input.isKeyPressed(Input.Keys.D) || Gdx.input.isKeyPressed(Input.Keys.RIGHT)) moveX += 1f;
            if (Gdx.input.isKeyPressed(Input.Keys.S) || Gdx.input.isKeyPressed(Input.Keys.DOWN)) moveY -= 1f;
            if (Gdx.input.isKeyPressed(Input.Keys.W) || Gdx.input.isKeyPressed(Input.Keys.UP)) moveY += 1f;

            if (moveX != 0f && moveY != 0f) {
                float invLen = 1f / 1.41421356f;
                moveX *= invLen;
                moveY *= invLen;
            }
        }

        boolean shootJustPressed = allowShoot && Gdx.input != null && Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        boolean shootHeld = allowShoot && Gdx.input != null && Gdx.input.isButtonPressed(Input.Buttons.LEFT);
        boolean dodgePressed = allowDash && Gdx.input != null && Gdx.input.isKeyJustPressed(Input.Keys.SPACE);

        gameManager.getPlayer().setInput(
            moveX, moveY, mouseWorldPos.x, mouseWorldPos.y,
            shootJustPressed, shootHeld, dodgePressed
        );

        if (currentStep != null) {
            currentStep.handleInput(this);
        }
    }

    @Override
    public void update(float delta) {
        if (finished) {
            return;
        }
        elapsedTime += delta;

        Player player = gameManager.getPlayer();
        ColourGridArena arena = gameManager.getGridArena();

        arena.update(delta, player, null);

        if (currentStep == null || currentStep.allowPlayerMovement()) {
            player.update(delta);
            arena.clampToIsometricStage(player);
        }
        if (currentStep == null || currentStep.allowPlayerShooting()) {
            player.handleShooting(gameManager.getBulletPool());
        }

        // Prevent lethal game-over inside the calibration tutorial
        if (player.getHp() < 1f) {
            player.heal(1f - player.getHp());
        }

        if (targetDummy != null && targetDummy.isActive()) {
            targetDummy.update(delta);
        }

        List<Enemy> activeEnemies = gameManager.getEnemyPool().getActiveObjects();
        for (int i = 0; i < activeEnemies.size(); i++) {
            Enemy enemy = activeEnemies.get(i);
            if (enemy.isActive()) {
                enemy.updateAI(delta, player, gameManager.getBulletPool());
                arena.clampToIsometricStage(enemy);
            }
        }

        List<Bullet> activeBullets = gameManager.getBulletPool().getActiveObjects();
        for (int i = 0; i < activeBullets.size(); i++) {
            Bullet bullet = activeBullets.get(i);
            if (bullet.isActive()) {
                bullet.update(delta);
            }
        }

        handleTutorialCollisions();

        gameManager.getBulletPool().cleanupInactive();
        gameManager.getEnemyPool().cleanupInactive();

        if (currentStep != null) {
            currentStep.update(this, delta);
        }
    }

    private void handleTutorialCollisions() {
        List<Bullet> activeBullets = gameManager.getBulletPool().getActiveObjects();
        List<Enemy> activeEnemies = gameManager.getEnemyPool().getActiveObjects();
        Player player = gameManager.getPlayer();

        for (int i = 0; i < activeBullets.size(); i++) {
            Bullet bullet = activeBullets.get(i);
            if (!bullet.isActive()) {
                continue;
            }
            if (bullet.isFromPlayer()) {
                if (targetDummy != null && targetDummy.isActive()
                        && bullet.getBounds().overlaps(targetDummy.getBounds())) {
                    boolean destroyed = targetDummy.takeDamage(bullet.getDamage());
                    bullet.setActive(false);
                    onDummyHit(bullet.getDamage(), destroyed);
                    continue;
                }
                for (int j = 0; j < activeEnemies.size(); j++) {
                    Enemy enemy = activeEnemies.get(j);
                    if (!enemy.isActive() || enemy.isInvulnerable()) {
                        continue;
                    }
                    if (bullet.getBounds().overlaps(enemy.getBounds())) {
                        enemy.takeDamage(bullet.getDamage());
                        bullet.setActive(false);
                        break;
                    }
                }
            } else if (bullet.getBounds().overlaps(player.getBounds())) {
                if (!player.isDodgeRolling()) {
                    player.takeDamage(1f);
                    bullet.setActive(false);
                }
            }
        }

        for (int j = 0; j < activeEnemies.size(); j++) {
            Enemy enemy = activeEnemies.get(j);
            if (enemy.isActive() && !enemy.isInvulnerable() && enemy.getBounds().overlaps(player.getBounds())) {
                if (!player.isDodgeRolling()) {
                    player.applyRedGridDamage(1f);
                }
            }
        }
    }

    public void finishTutorialAndStartLevel1() {
        if (finished) {
            return;
        }
        finished = true;
        cleanupTutorialResources();
        gameManager.getLevelPacingController().reset();
        gameManager.startNewGame();
        if (postTutorialNotice != null && !postTutorialNotice.isEmpty()) {
            gameManager.showNotification(postTutorialNotice, 2.5f);
        }
    }

    private void cleanupTutorialResources() {
        if (currentStep != null) {
            currentStep.exit(this);
            currentStep = null;
        }
        waypoints.clear();
        diamonds.clear();
        targetDummy = null;
        playerSpawnEffect = null;

        Player player = gameManager.getPlayer();
        player.setTutorialListener(null);
        player.setDropOffsetY(0f);
        player.setSpawnTintActive(false);
        gameManager.setCameraShakeIntensity(0f);
        gameManager.getBulletPool().freeAll();
        gameManager.getEnemyPool().freeAll();
        gameManager.getHudFacade().clearTutorialObjectiveHint();
        gameManager.getHudFacade().hideDialogue();
    }

    @Override
    public void renderWorldShapes(ShapeRenderer shapeRenderer) {
        gameManager.getGridArena().render(shapeRenderer);
        gameManager.getLevelPacingController().renderGroundEffects(shapeRenderer);
        if (playerSpawnEffect != null) {
            playerSpawnEffect.renderGroundEffect(shapeRenderer);
        }

        for (int i = 0; i < waypoints.size(); i++) {
            waypoints.get(i).render(shapeRenderer);
        }
        for (int i = 0; i < diamonds.size(); i++) {
            diamonds.get(i).renderShape(shapeRenderer);
        }
        if (targetDummy != null && targetDummy.isActive()) {
            targetDummy.render(shapeRenderer);
        }

        List<Enemy> enemies = gameManager.getEnemyPool().getActiveObjects();
        for (int i = 0; i < enemies.size(); i++) {
            enemies.get(i).render(shapeRenderer);
        }

        List<Bullet> bullets = gameManager.getBulletPool().getActiveObjects();
        for (int i = 0; i < bullets.size(); i++) {
            bullets.get(i).render(shapeRenderer);
        }

        Player player = gameManager.getPlayer();
        float dropRatio = Math.min(1f, player.getDropOffsetY() / 520f);
        float shadowScale = 1f - dropRatio * 0.65f;
        float shadowW = player.getWidth() * (player.isDodgeRolling() ? 1.25f : 0.90f) * shadowScale;
        float shadowH = player.getHeight() * (player.isDodgeRolling() ? 0.28f : 0.35f) * shadowScale;
        shapeRenderer.setColor(0f, 0f, 0f, (player.isDodgeRolling() ? 0.35f : 0.40f) * shadowScale);
        shapeRenderer.ellipse(
            player.getCenterX() - shadowW * 0.5f,
            player.getY() + 2f - shadowH * 0.5f,
            shadowW,
            shadowH
        );
        player.render(shapeRenderer);

        gameManager.getLevelPacingController().renderLightBeams(shapeRenderer);
        if (playerSpawnEffect != null) {
            playerSpawnEffect.renderBeamEffect(shapeRenderer);
        }
    }

    @Override
    public void renderWorldSprites(SpriteBatch spriteBatch) {
        for (int i = 0; i < diamonds.size(); i++) {
            diamonds.get(i).renderSprite(spriteBatch);
        }

        List<Enemy> enemies = gameManager.getEnemyPool().getActiveObjects();
        Player player = gameManager.getPlayer();

        for (int i = 0; i < enemies.size(); i++) {
            Enemy enemy = enemies.get(i);
            if (enemy.isDying()) {
                enemy.render(spriteBatch);
            }
        }
        for (int i = 0; i < enemies.size(); i++) {
            Enemy enemy = enemies.get(i);
            if (!enemy.isDying() && enemy.getY() > player.getY()) {
                enemy.render(spriteBatch);
            }
        }

        player.render(spriteBatch);

        for (int i = 0; i < enemies.size(); i++) {
            Enemy enemy = enemies.get(i);
            if (!enemy.isDying() && enemy.getY() <= player.getY()) {
                enemy.render(spriteBatch);
            }
        }

        List<Bullet> bullets = gameManager.getBulletPool().getActiveObjects();
        for (int i = 0; i < bullets.size(); i++) {
            bullets.get(i).render(spriteBatch);
        }
    }

    @Override
    public void renderUiShapes(ShapeRenderer shapeRenderer) {
    }

    @Override
    public void renderUiSprites(SpriteBatch spriteBatch, BitmapFont font, GlyphLayout glyphLayout) {
        gameManager.getHudFacade().render(spriteBatch);
    }

    @Override
    public void exit() {
        if (!finished) {
            cleanupTutorialResources();
            gameManager.getLevelPacingController().reset();
        }
    }

    @Override
    public void onPlayerMoved(float distanceMoved) {
        if (currentStep != null) {
            currentStep.onPlayerMoved(this, distanceMoved);
        }
    }

    @Override
    public void onPlayerShot(String weaponName) {
        if (currentStep != null) {
            currentStep.onPlayerShot(this, weaponName);
        }
    }

    @Override
    public void onWeaponSwitched(String weaponName) {
        if (currentStep != null) {
            currentStep.onWeaponSwitched(this, weaponName);
        }
    }

    @Override
    public void onPlayerDashed() {
        if (currentStep != null) {
            currentStep.onPlayerDashed(this);
        }
    }

    @Override
    public void onTutorialDiamondCollected(int totalCollected) {
        if (currentStep != null) {
            currentStep.onTutorialDiamondCollected(this, totalCollected);
        }
    }

    @Override
    public void onDummyHit(float damage, boolean destroyed) {
        if (currentStep != null) {
            currentStep.onDummyHit(this, damage, destroyed);
        }
    }

    public GameManager getGameManager() {
        return gameManager;
    }

    public List<TutorialWaypoint> getWaypoints() {
        return waypoints;
    }

    public List<TutorialDiamond> getDiamonds() {
        return diamonds;
    }

    public TutorialDummy getTargetDummy() {
        return targetDummy;
    }

    public void setTargetDummy(TutorialDummy targetDummy) {
        this.targetDummy = targetDummy;
    }

    public EnemyDropEffect getPlayerSpawnEffect() {
        return playerSpawnEffect;
    }

    public void setPlayerSpawnEffect(EnemyDropEffect playerSpawnEffect) {
        this.playerSpawnEffect = playerSpawnEffect;
    }
}
