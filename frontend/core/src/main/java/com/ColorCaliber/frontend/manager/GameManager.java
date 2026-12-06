package com.ColorCaliber.frontend.manager;

import com.ColorCaliber.frontend.entity.Bullet;
import com.ColorCaliber.frontend.entity.DoTDebuffComponent;
import com.ColorCaliber.frontend.entity.Enemy;
import com.ColorCaliber.frontend.entity.Player;
import com.ColorCaliber.frontend.grid.ColourGridArena;
import com.ColorCaliber.frontend.hud.HudEventListener;
import com.ColorCaliber.frontend.hud.HudFacade;
import com.ColorCaliber.frontend.pool.BulletPool;
import com.ColorCaliber.frontend.pool.EnemyPool;
import com.ColorCaliber.frontend.state.EndingCutsceneState;
import com.ColorCaliber.frontend.state.GameOverState;
import com.ColorCaliber.frontend.state.GameStateManager;
import com.ColorCaliber.frontend.state.PlayingState;
import com.ColorCaliber.frontend.state.VictoryState;
import com.ColorCaliber.frontend.state.pacing.LevelPacingController;
import com.ColorCaliber.frontend.state.round.RoundManager;
import com.ColorCaliber.frontend.state.wave.BossWaveState;
import com.ColorCaliber.frontend.state.wave.WaveClearedState;
import com.ColorCaliber.frontend.state.wave.WaveManager;
import com.ColorCaliber.frontend.state.wave.WaveState;
import com.ColorCaliber.frontend.visual.SynthwaveBackground;

import java.util.List;

public class GameManager implements ColourGridArena.BlueGridListener {

    public enum GameState {
        PLAYING,
        VICTORY,
        GAME_OVER
    }

    public static final float WORLD_WIDTH = 1280f;
    public static final float WORLD_HEIGHT = 720f;
    public static final float ARENA_WIDTH = 1200f;
    public static final float ARENA_HEIGHT = 800f;
    public static final int MAX_ROUNDS = 5;
    public static final int WEAPON_UPGRADE_THRESHOLD = 999;
    public static final int WEAPON_SHOP_UNLOCK_ROUND = 2;
    public static final int SHOTGUN_COST = 25;
    public static final int SMG_COST = 25;
    public static final int DOT_UPGRADE_COST = 30;
    public static final float LEVEL_1_BPM = 100f;
    public static final float BPM_INCREMENT_PER_LEVEL = 10f;
    public static final int BEAT_SUBDIVISIONS = 1;

    private static GameManager instance;

    private final GameStateManager stateManager;
    private final RoundManager roundManager;
    private final LevelPacingController levelPacingController;
    private GameState gameState;
    private final Player player;
    private final ColourGridArena gridArena;
    private final BeatTracker beatTracker;
    private final SynthwaveBackground synthwaveBackground;
    private final BulletPool bulletPool;
    private final EnemyPool enemyPool;
    private final HudFacade hudFacade;
    private final HudEventListener hudListener;

    private int blueGridPoints;
    private int diamondsCollected;
    private int globalDiamonds;
    private int score;
    private int nextLevelUpPointTarget;
    private boolean weaponChoiceAvailable;

    private float elapsedTime;
    private float bestCompletionTime;
    private int finalScore;
    private int highScore;

    private float roundBannerTimer;
    private String statusNotification;
    private float notificationTimer;
    private float cameraShakeIntensity;

    private GameManager() {
        this.stateManager = new GameStateManager();
        this.roundManager = new RoundManager(this);
        this.levelPacingController = new LevelPacingController(this);
        this.bulletPool = new BulletPool();
        this.enemyPool = new EnemyPool();
        this.gridArena = new ColourGridArena(ARENA_WIDTH, ARENA_HEIGHT);
        this.beatTracker = new BeatTracker(LEVEL_1_BPM, BEAT_SUBDIVISIONS, 0f);
        this.beatTracker.addListener(this.gridArena);
        this.synthwaveBackground = new SynthwaveBackground();
        this.hudFacade = new HudFacade();
        this.hudListener = this.hudFacade;
        this.player = new Player(ARENA_WIDTH * 0.5f - 16f, 220f, ARENA_WIDTH, ARENA_HEIGHT);
        this.player.setHudListener(this.hudListener);
        this.bestCompletionTime = -1f;
        this.highScore = 0;

        startNewGame();
    }

    public static synchronized GameManager getInstance() {
        if (instance == null) {
            instance = new GameManager();
        }
        return instance;
    }

    public void startNewGame() {
        this.gameState = GameState.PLAYING;
        this.blueGridPoints = 0;
        this.diamondsCollected = 0;
        this.globalDiamonds = 0;
        this.score = 0;
        this.nextLevelUpPointTarget = 999;
        this.weaponChoiceAvailable = false;
        this.elapsedTime = 0f;
        this.finalScore = 0;
        this.statusNotification = null;
        this.notificationTimer = 0f;
        this.cameraShakeIntensity = 0f;

        bulletPool.freeAll();
        enemyPool.freeAll();
        levelPacingController.reset();
        if (hudFacade.getArenaShopOverlay().isOpen()) {
            hudFacade.getArenaShopOverlay().close();
        }
        hudFacade.resetForCombat();
        player.reset(ARENA_WIDTH * 0.5f - 16f, 220f);
        gridArena.getDotMatrixWalls().reset();

        roundManager.startFirstRound();
        stateManager.setState(new PlayingState(this));

        hudListener.onDiamondsChanged(globalDiamonds);
        hudListener.onScoreChanged(score);
        notifyWaveChanged();
        refreshShopPrompt();
        hudListener.onTriggerBanner("LEVEL 1", "WAVE 1 / 3");
    }

    public void resetRoundProgress() {
        this.diamondsCollected = 0;
        this.roundBannerTimer = 0f;
    }

    public void advanceToNextRound() {
        roundManager.advanceToNextRound();
    }

    public void jumpToLevel(int targetRound) {
        if (getGameState() != GameState.PLAYING) {
            this.gameState = GameState.PLAYING;
            hudFacade.resetForCombat();
            player.reset(ARENA_WIDTH * 0.5f - 16f, 220f);
            stateManager.setState(new PlayingState(this));
        }
        roundManager.jumpToRound(targetRound);
        hudListener.onDiamondsChanged(globalDiamonds);
        hudListener.onScoreChanged(score);
        notifyWaveChanged();
        refreshShopPrompt();
    }

    public void update(float delta) {
        if (notificationTimer > 0f) {
            notificationTimer -= delta;
        }
        if (roundBannerTimer > 0f) {
            roundBannerTimer -= delta;
        }

        synthwaveBackground.update(delta);
        stateManager.update(delta);
        hudFacade.update(delta);
    }

    public void updateVisualEffects(float delta) {
        gridArena.updateWallsOnly(delta);
    }

    public void updateDeathSequence(float delta) {
        gridArena.updateDeathSequence(delta);
        List<Enemy> activeEnemies = enemyPool.getActiveObjects();
        for (int i = 0; i < activeEnemies.size(); i++) {
            Enemy enemy = activeEnemies.get(i);
            if (enemy.isActive()) {
                enemy.updatePostPlayerDeath(delta);
            }
        }
        enemyPool.cleanupInactive();
    }

    public void updateGameplay(float delta) {
        if (isShopOverlayOpen()) {
            gridArena.updateWallsOnly(delta);
            return;
        }
        elapsedTime += delta;

        beatTracker.update(delta, AudioManager.getInstance());
        gridArena.update(delta, player, this);
        levelPacingController.update(delta);
        if (getGameState() != GameState.PLAYING) {
            return;
        }

        player.update(delta);
        gridArena.clampToIsometricStage(player);
        player.handleShooting(bulletPool);

        if (player.isDead()) {
            onPlayerDeath();
            return;
        }

        List<Enemy> activeEnemies = enemyPool.getActiveObjects();
        for (int i = 0; i < activeEnemies.size(); i++) {
            Enemy enemy = activeEnemies.get(i);
            if (enemy.isActive()) {
                enemy.updateAI(delta, player, bulletPool);
                gridArena.clampToIsometricStage(enemy);
            }
        }

        for (int i = 0; i < activeEnemies.size(); i++) {
            Enemy a = activeEnemies.get(i);
            if (!a.isActive() || a.isDying() || a.isDropping()) continue;
            for (int j = i + 1; j < activeEnemies.size(); j++) {
                Enemy b = activeEnemies.get(j);
                if (!b.isActive() || b.isDying() || b.isDropping()) continue;
                float dx = b.getCenterX() - a.getCenterX();
                float dy = b.getCenterY() - a.getCenterY();
                float minDist = Math.max(36f, (a.getWidth() + b.getWidth()) * 0.55f);
                float distSq = dx * dx + dy * dy;
                if (distSq > 0.0001f && distSq < minDist * minDist) {
                    float dist = (float) Math.sqrt(distSq);
                    float push = (minDist - dist) * 0.5f;
                    float nx = dx / dist;
                    float ny = dy / dist;
                    a.setPosition(a.getX() - nx * push, a.getY() - ny * push);
                    b.setPosition(b.getX() + nx * push, b.getY() + ny * push);
                    gridArena.clampToIsometricStage(a);
                    gridArena.clampToIsometricStage(b);
                }
            }
        }

        List<Bullet> activeBullets = bulletPool.getActiveObjects();
        for (int i = 0; i < activeBullets.size(); i++) {
            Bullet bullet = activeBullets.get(i);
            if (bullet.isActive()) {
                bullet.update(delta);
            }
        }

        handleCollisions();

        bulletPool.cleanupInactive();
        enemyPool.cleanupInactive();

        roundManager.update(delta);
    }

    private void handleCollisions() {
        List<Bullet> activeBullets = bulletPool.getActiveObjects();
        List<Enemy> activeEnemies = enemyPool.getActiveObjects();

        for (int i = 0; i < activeBullets.size(); i++) {
            Bullet bullet = activeBullets.get(i);
            if (!bullet.isActive()) continue;

            if (bullet.isFromPlayer()) {
                for (int j = 0; j < activeEnemies.size(); j++) {
                    Enemy enemy = activeEnemies.get(j);
                    if (!enemy.isActive() || enemy.isInvulnerable()) continue;

                    if (bullet.getBounds().overlaps(enemy.getBounds())) {
                        enemy.takeDamage(bullet.getDamage());
                        if (bullet.appliesDoT()) {
                            enemy.applyDoT(DoTDebuffComponent.DEFAULT_DPS, DoTDebuffComponent.DEFAULT_DURATION);
                        }
                        bullet.setActive(false);
                        break;
                    }
                }
            } else {
                if (bullet.getBounds().overlaps(player.getBounds())) {
                    if (!player.isDodgeRolling()) {
                        player.takeDamage(1f);
                        bullet.setActive(false);
                    }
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

    @Override
    public void onBlueGridCollected() {
        blueGridPoints++;
        AudioManager.getInstance().playBluePointCollectSound();

        if (!player.isWeaponUpgraded() && blueGridPoints >= WEAPON_UPGRADE_THRESHOLD) {
            weaponChoiceAvailable = true;
            showNotification("BLUE GRID COLLECTED! Press [1] Shotgun or [2] SMG to Upgrade!", 4.0f);
        } else if (player.isWeaponUpgraded() && blueGridPoints >= nextLevelUpPointTarget) {
            player.upgradeCurrentWeaponLevel();
            nextLevelUpPointTarget += WEAPON_UPGRADE_THRESHOLD;
            showNotification("WEAPON UPGRADED TO " + player.getWeapon().getName() + " (+HP)!", 2.5f);
        } else {
            showNotification("+1 Blue Point! (" + blueGridPoints + " pts)", 1.2f);
        }
    }

    @Override
    public void onDiamondCollected(int collectedCount, int totalCount) {
        this.diamondsCollected = collectedCount;
        this.globalDiamonds++;
        this.score += 100;
        AudioManager.getInstance().playBluePointCollectSound();

        hudListener.onDiamondsChanged(globalDiamonds);
        hudListener.onScoreChanged(score);
        refreshShopPrompt();

        if (canBuyWeapon()) {
            showNotification("+100! Diamonds: " + globalDiamonds + " — Press [1] Shotgun (" + SHOTGUN_COST + ") or [2] SMG (" + SMG_COST + ")!", 2.5f);
        } else {
            showNotification("+100! Diamonds: " + globalDiamonds, 1.5f);
        }
    }

    public boolean isShopOverlayOpen() {
        return hudFacade != null && hudFacade.getArenaShopOverlay().isOpen();
    }

    public void openIntermissionShop(int afterRound, Runnable onComplete) {
        bulletPool.freeAll();
        enemyPool.freeAll();
        hudFacade.setNextWaveTimerText(null);
        hudFacade.getArenaShopOverlay().open(afterRound, onComplete);
    }

    public String purchaseIntermissionWeapon(int option) {
        if (option == 1) {
            if (globalDiamonds < SHOTGUN_COST) {
                return "Need " + SHOTGUN_COST + " Diamonds for Shotgun! (Have " + globalDiamonds + ")";
            }
            globalDiamonds -= SHOTGUN_COST;
            player.chooseShotgun();
            weaponChoiceAvailable = false;
            hudListener.onDiamondsChanged(globalDiamonds);
            refreshShopPrompt();
            AudioManager.getInstance().playUpgradeSound();
            return "EQUIPPED SHOTGUN (-" + SHOTGUN_COST + " DIAMONDS)!";
        }
        if (option == 2) {
            if (globalDiamonds < SMG_COST) {
                return "Need " + SMG_COST + " Diamonds for Rapid SMG! (Have " + globalDiamonds + ")";
            }
            globalDiamonds -= SMG_COST;
            player.chooseSmg();
            weaponChoiceAvailable = false;
            hudListener.onDiamondsChanged(globalDiamonds);
            refreshShopPrompt();
            AudioManager.getInstance().playUpgradeSound();
            return "EQUIPPED RAPID SMG (-" + SMG_COST + " DIAMONDS)!";
        }
        return "";
    }

    public String purchaseDotUpgrade() {
        if (player.isDotUpgradeOwned()) {
            return "DoT UPGRADE ALREADY OWNED!";
        }
        if (globalDiamonds < DOT_UPGRADE_COST) {
            return "Need " + DOT_UPGRADE_COST + " Diamonds for UPGRADE! (Have " + globalDiamonds + ")";
        }
        globalDiamonds -= DOT_UPGRADE_COST;
        player.unlockDotUpgrade();
        hudListener.onDiamondsChanged(globalDiamonds);
        refreshShopPrompt();
        AudioManager.getInstance().playUpgradeSound();
        return "SMG & SHOTGUN UPGRADED WITH 10 DPS DoT (5.0s)!";
    }

    public boolean isWeaponShopUnlocked() {
        return getCurrentRound() >= WEAPON_SHOP_UNLOCK_ROUND && !player.isWeaponUpgraded();
    }

    public boolean isDotShopUnlocked() {
        return getCurrentRound() >= 4 && !player.isDotUpgradeOwned();
    }

    public boolean canBuyWeapon() {
        return isWeaponShopUnlocked() && globalDiamonds >= Math.min(SHOTGUN_COST, SMG_COST);
    }

    public boolean canBuyDotUpgrade() {
        return isDotShopUnlocked() && globalDiamonds >= DOT_UPGRADE_COST;
    }

    public void selectDotUpgrade() {
        if (!isDotShopUnlocked()) return;
        if (globalDiamonds < DOT_UPGRADE_COST) {
            showNotification("Need " + DOT_UPGRADE_COST + " Diamonds for DoT UPGRADE! (Have " + globalDiamonds + ")", 2.0f);
            return;
        }
        String msg = purchaseDotUpgrade();
        showNotification(msg, 3.0f);
    }

    public void selectWeaponUpgrade(int option) {
        if (!isWeaponShopUnlocked() || player.isWeaponUpgraded()) return;

        if (option == 1) {
            if (globalDiamonds < SHOTGUN_COST) {
                showNotification("Need " + SHOTGUN_COST + " Diamonds for Shotgun! (Have " + globalDiamonds + ")", 2.0f);
                return;
            }
            globalDiamonds -= SHOTGUN_COST;
            player.chooseShotgun();
            weaponChoiceAvailable = false;
            hudListener.onDiamondsChanged(globalDiamonds);
            refreshShopPrompt();
            AudioManager.getInstance().playUpgradeSound();
            showNotification("Bought SHOTGUN (-" + SHOTGUN_COST + " Diamonds)!", 3.0f);
        } else if (option == 2) {
            if (globalDiamonds < SMG_COST) {
                showNotification("Need " + SMG_COST + " Diamonds for SMG! (Have " + globalDiamonds + ")", 2.0f);
                return;
            }
            globalDiamonds -= SMG_COST;
            player.chooseSmg();
            weaponChoiceAvailable = false;
            hudListener.onDiamondsChanged(globalDiamonds);
            refreshShopPrompt();
            AudioManager.getInstance().playUpgradeSound();
            showNotification("Bought RAPID SMG (-" + SMG_COST + " Diamonds)!", 3.0f);
        }
    }

    public void onVictory() {
        this.gameState = GameState.VICTORY;
        this.finalScore = this.score;
        this.cameraShakeIntensity = 0f;
        levelPacingController.reset();

        if (bestCompletionTime < 0f || elapsedTime < bestCompletionTime) {
            bestCompletionTime = elapsedTime;
        }
        if (finalScore > highScore) {
            highScore = finalScore;
        }

        gridArena.getDotMatrixWalls().triggerVictory();
        stateManager.setState(new EndingCutsceneState(this));
    }

    public void onPlayerDeath() {
        this.gameState = GameState.GAME_OVER;
        this.finalScore = this.score;
        if (finalScore > highScore) {
            highScore = finalScore;
        }

        bulletPool.freeAll();
        this.cameraShakeIntensity = 0f;
        levelPacingController.reset();
        List<Enemy> activeEnemies = enemyPool.getActiveObjects();
        for (int i = 0; i < activeEnemies.size(); i++) {
            activeEnemies.get(i).onPlayerDied();
        }

        gridArena.getDotMatrixWalls().triggerPlayerDeath();
        gridArena.triggerPlayerDeath(player.getCenterX(), player.getY() + 4f);
        stateManager.setState(new GameOverState(this));
    }

    public void showNotification(String message, float duration) {
        this.statusNotification = message;
        this.notificationTimer = duration;
        if (hudListener != null && message != null && !message.startsWith("+100!") && !message.startsWith("+1 Blue")) {
            int splitIdx = message.indexOf('!');
            if (splitIdx > 0 && splitIdx < message.length() - 2) {
                String title = message.substring(0, splitIdx + 1).trim();
                String subtitle = message.substring(splitIdx + 1).trim();
                hudListener.onTriggerBanner(title, subtitle);
            } else {
                hudListener.onTriggerBanner(message, null);
            }
        }
    }

    public void notifyWaveChanged() {
        if (hudListener == null) {
            return;
        }
        int level = getCurrentRound();
        int maxLevel = MAX_ROUNDS;
        WaveState currentWave = roundManager.getWaveManager().getCurrentState();
        int wave = Math.max(1, roundManager.getWaveManager().getWaveNumber());
        int maxWave = (level >= 5) ? 1 : 3;

        hudListener.onWaveInfoChanged(level, maxLevel, wave, maxWave);
        if (!levelPacingController.isCombatActive()) {
            // Preserve the intro status text while the level intro sequence is running
        } else if (currentWave instanceof BossWaveState) {
            hudFacade.setWaveOverrideText("BOSS WAVE");
        } else if (currentWave instanceof WaveClearedState) {
            hudFacade.setWaveOverrideText(currentWave.getWaveLabel());
        } else {
            hudFacade.setWaveOverrideText(null);
        }
        refreshShopPrompt();
    }

    public void updateWaveCountdownText(String text) {
        if (hudFacade != null) {
            hudFacade.setWaveOverrideText(text);
        }
    }

    public void refreshShopPrompt() {
        if (hudFacade == null) {
            return;
        }
        boolean weaponOpen = isWeaponShopUnlocked();
        boolean dotOpen = isDotShopUnlocked();
        if (weaponOpen && dotOpen) {
            String shopText = "GUN SHOP: [1] SHOTGUN (" + SHOTGUN_COST
                + "D)  |  [2] SMG (" + SMG_COST + "D)  |  [3] DoT UPGRADE (" + DOT_UPGRADE_COST + "D)";
            hudFacade.setWeaponShopPrompt(shopText, canBuyWeapon() || canBuyDotUpgrade());
        } else if (weaponOpen) {
            String shopText = "GUN SHOP: [1] SHOTGUN (" + SHOTGUN_COST
                + " DIAMONDS)  |  [2] SMG (" + SMG_COST + " DIAMONDS)";
            hudFacade.setWeaponShopPrompt(shopText, canBuyWeapon());
        } else if (dotOpen) {
            String shopText = "UPGRADE SHOP: [3] DoT UPGRADE (" + DOT_UPGRADE_COST + " DIAMONDS)";
            hudFacade.setWeaponShopPrompt(shopText, canBuyDotUpgrade());
        } else {
            hudFacade.setWeaponShopPrompt(null, false);
        }
    }

    public HudFacade getHudFacade() {
        return hudFacade;
    }

    public HudEventListener getHudListener() {
        return hudListener;
    }

    public GameStateManager getStateManager() {
        return stateManager;
    }

    public RoundManager getRoundManager() {
        return roundManager;
    }

    public LevelPacingController getLevelPacingController() {
        return levelPacingController;
    }

    public WaveManager getWaveManager() {
        return roundManager.getWaveManager();
    }

    public GameState getGameState() {
        if (stateManager != null) {
            if (stateManager.getCurrentState() instanceof PlayingState) return GameState.PLAYING;
            if (stateManager.getCurrentState() instanceof GameOverState) return GameState.GAME_OVER;
            if (stateManager.getCurrentState() instanceof VictoryState) return GameState.VICTORY;
        }
        return gameState;
    }

    public Player getPlayer() {
        return player;
    }

    public ColourGridArena getGridArena() {
        return gridArena;
    }

    public BeatTracker getBeatTracker() {
        return beatTracker;
    }

    public SynthwaveBackground getSynthwaveBackground() {
        return synthwaveBackground;
    }

    public BulletPool getBulletPool() {
        return bulletPool;
    }

    public EnemyPool getEnemyPool() {
        return enemyPool;
    }

    public int getCurrentRound() {
        return roundManager.getCurrentRoundNumber();
    }

    public String getCurrentWaveLabel() {
        return roundManager.getWaveManager().getWaveLabel();
    }

    public int getBlueGridPoints() {
        return blueGridPoints;
    }

    public int getDiamondsCollected() {
        return diamondsCollected;
    }

    public int getGlobalDiamonds() {
        return globalDiamonds;
    }

    public int getTotalDiamonds() {
        return ColourGridArena.TOTAL_DIAMONDS_PER_ROUND;
    }

    public int getScore() {
        return score;
    }

    public boolean isWeaponChoiceAvailable() {
        return weaponChoiceAvailable;
    }

    public float getElapsedTime() {
        return elapsedTime;
    }

    public float getBestCompletionTime() {
        return bestCompletionTime;
    }

    public int getFinalScore() {
        return finalScore;
    }

    public int getHighScore() {
        return highScore;
    }

    public int getTotalEnemiesLeftInRound() {
        return roundManager.getWaveManager().getTotalEnemiesLeft();
    }

    public String getStatusNotification() {
        return notificationTimer > 0f ? statusNotification : null;
    }

    public float getCameraShakeIntensity() {
        return cameraShakeIntensity;
    }

    public void setCameraShakeIntensity(float cameraShakeIntensity) {
        this.cameraShakeIntensity = Math.max(0f, cameraShakeIntensity);
    }
}
