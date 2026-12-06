package com.ColorCaliber.frontend.hud;

import com.ColorCaliber.frontend.manager.AssetManager;
import com.ColorCaliber.frontend.manager.GameManager;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/**
 * Facade and {@link HudEventListener} acting as the single entry point for HUD
 * updates, state transitions, and rendering.
 */
public class HudFacade implements HudEventListener {

    private static final float MARGIN_LEFT = 24f;
    private static final float TOP_Y = GameManager.WORLD_HEIGHT - 20f;

    private final HudGroup combatHudGroup;
    private final HeartVitalityWidget heartWidget;
    private final DodgeCooldownWidget dodgeWidget;
    private final DiamondCounterWidget diamondWidget;
    private final ScoreAndWeaponWidget scoreAndWeaponWidget;
    private final WaveHeaderWidget waveHeaderWidget;
    private final DialogueBoxWidget dialogueBoxWidget;

    private final CombatHudState combatState = new CombatHudState();
    private final BannerTransitionState bannerState = new BannerTransitionState();
    private final RunEndHudState runEndState = new RunEndHudState();
    private HudState currentState;

    private String shopPromptText;
    private boolean shopAffordable;
    private String nextWaveTimerText;
    private final ArenaShopOverlay arenaShopOverlay = new ArenaShopOverlay();
    private String tutorialObjectiveHint;

    public HudFacade() {
        AssetManager.getInstance().ensureLoaded();

        float heartY = TOP_Y - 36f;              // 664
        float dodgeY = heartY - 10f - 33f;       // 621
        float diamondY = dodgeY - 12f - 26f;     // 583
        float scoreY = diamondY - 16f;           // 567

        this.heartWidget = new HeartVitalityWidget(MARGIN_LEFT, heartY);
        this.dodgeWidget = new DodgeCooldownWidget(MARGIN_LEFT, dodgeY);
        this.diamondWidget = new DiamondCounterWidget(MARGIN_LEFT, diamondY);
        this.scoreAndWeaponWidget = new ScoreAndWeaponWidget(MARGIN_LEFT, scoreY);
        this.waveHeaderWidget = new WaveHeaderWidget(GameManager.WORLD_WIDTH - MARGIN_LEFT, GameManager.WORLD_HEIGHT - 22f);
        this.dialogueBoxWidget = new DialogueBoxWidget();

        this.combatHudGroup = new HudGroup(0f, 0f, GameManager.WORLD_WIDTH, GameManager.WORLD_HEIGHT);
        HudGroup topLeftGroup = new HudGroup(MARGIN_LEFT, scoreY - 22f, 260f, TOP_Y - (scoreY - 22f));
        topLeftGroup.addChild(heartWidget);
        topLeftGroup.addChild(dodgeWidget);
        topLeftGroup.addChild(diamondWidget);
        topLeftGroup.addChild(scoreAndWeaponWidget);

        this.combatHudGroup.addChild(topLeftGroup);
        this.combatHudGroup.addChild(waveHeaderWidget);

        this.currentState = combatState;
        this.currentState.enter(this);
    }

    public void update(float delta) {
        if (currentState != null) {
            currentState.update(this, delta);
        }
        arenaShopOverlay.update(delta);
    }

    public void render(SpriteBatch batch) {
        if (currentState != null) {
            currentState.render(this, batch);
        }
        if (arenaShopOverlay.isOpen()) {
            arenaShopOverlay.render(batch, GameManager.getInstance());
        }
    }

    public void resetForCombat() {
        this.shopPromptText = null;
        this.shopAffordable = false;
        this.nextWaveTimerText = null;
        this.tutorialObjectiveHint = null;
        this.waveHeaderWidget.setOverrideWaveText(null);
        this.dialogueBoxWidget.hide();
        setState(combatState);
    }

    public void setTutorialObjectiveHint(String tutorialObjectiveHint) {
        this.tutorialObjectiveHint = tutorialObjectiveHint;
    }

    public void clearTutorialObjectiveHint() {
        this.tutorialObjectiveHint = null;
    }

    public String getTutorialObjectiveHint() {
        return tutorialObjectiveHint;
    }

    public void showDialogue(String speaker, String message, String objectiveText,
                             String stepLabel, boolean showNextPrompt) {
        dialogueBoxWidget.showMessage(speaker, message, objectiveText, stepLabel, showNextPrompt);
    }

    public void updateDialogueObjective(String objectiveText) {
        dialogueBoxWidget.setObjectiveText(objectiveText);
    }

    public void hideDialogue() {
        dialogueBoxWidget.hide();
    }

    public boolean isDialogueTypingComplete() {
        return dialogueBoxWidget.isTypingComplete();
    }

    public void finishDialogueTyping() {
        dialogueBoxWidget.finishTyping();
    }

    public DialogueBoxWidget getDialogueBoxWidget() {
        return dialogueBoxWidget;
    }

    public void returnToCombatState() {
        setState(combatState);
    }

    public void showRunEnd(boolean victory, long finalScore, long highScore,
                           int diamondsCollected, float elapsedTime, float overlayAlpha) {
        runEndState.configure(victory, finalScore, highScore, diamondsCollected, elapsedTime, overlayAlpha);
        setState(runEndState);
    }

    public void updateRunEndAlpha(float overlayAlpha) {
        runEndState.setOverlayAlpha(overlayAlpha);
    }

    public void setWeaponShopPrompt(String shopPromptText, boolean shopAffordable) {
        this.shopPromptText = shopPromptText;
        this.shopAffordable = shopAffordable;
    }

    public void setWaveOverrideText(String text) {
        waveHeaderWidget.setOverrideWaveText(text);
    }

    private void setState(HudState nextState) {
        if (currentState == nextState) {
            return;
        }
        if (currentState != null) {
            currentState.exit(this);
        }
        this.currentState = nextState;
        if (currentState != null) {
            currentState.enter(this);
        }
    }

    @Override
    public void onLivesChanged(int currentLives, int maxLives) {
        heartWidget.setLives(currentLives, maxLives);
    }

    @Override
    public void onDodgeChargeChanged(float chargeRatio) {
        dodgeWidget.setChargeRatio(chargeRatio);
    }

    @Override
    public void onDiamondsChanged(int diamonds) {
        diamondWidget.setDiamonds(diamonds);
    }

    @Override
    public void onScoreChanged(long score) {
        scoreAndWeaponWidget.setScore(score);
    }

    @Override
    public void onWeaponChanged(String weaponName, String caliberColorKey) {
        scoreAndWeaponWidget.setWeapon(weaponName, caliberColorKey);
        dodgeWidget.setCaliberColorKey(caliberColorKey);
    }

    @Override
    public void onWaveInfoChanged(int level, int maxLevel, int wave, int maxWave) {
        waveHeaderWidget.setWaveInfo(level, maxLevel, wave, maxWave);
    }

    @Override
    public void onTriggerBanner(String title, String subtitle) {
        if (currentState == runEndState) {
            return;
        }
        bannerState.configure(title, subtitle);
        if (currentState != bannerState) {
            setState(bannerState);
        } else {
            bannerState.enter(this);
        }
    }

    @Override
    public void onCombatLive(int level, String waveLabel) {
        waveHeaderWidget.setOverrideWaveText(null);
        String subtitle = (waveLabel != null && !waveLabel.isEmpty())
            ? "LEVEL " + level + " — " + waveLabel
            : "LEVEL " + level;
        onTriggerBanner("FIGHT!", subtitle);
    }

    public HudGroup getCombatHudGroup() {
        return combatHudGroup;
    }

    public CombatHudState getCombatState() {
        return combatState;
    }

    public String getShopPromptText() {
        return shopPromptText;
    }

    public boolean isShopAffordable() {
        return shopAffordable;
    }

    public String getNextWaveTimerText() {
        return nextWaveTimerText;
    }

    public void setNextWaveTimerText(String nextWaveTimerText) {
        this.nextWaveTimerText = nextWaveTimerText;
    }

    public ArenaShopOverlay getArenaShopOverlay() {
        return arenaShopOverlay;
    }
}
