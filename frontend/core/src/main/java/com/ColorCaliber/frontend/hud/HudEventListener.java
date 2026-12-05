package com.ColorCaliber.frontend.hud;

/**
 * Observer interface decoupling gameplay entities and managers from HUD rendering.
 */
public interface HudEventListener {

    void onLivesChanged(int currentLives, int maxLives);

    void onDodgeChargeChanged(float chargeRatio);

    void onDiamondsChanged(int diamonds);

    void onScoreChanged(long score);

    void onWeaponChanged(String weaponName, String caliberColorKey);

    void onWaveInfoChanged(int level, int maxLevel, int wave, int maxWave);

    void onTriggerBanner(String title, String subtitle);

    /**
     * Notifies the HUD that the level intro sequence has finished and combat is live.
     */
    default void onCombatLive(int level, String waveLabel) {
        onTriggerBanner("FIGHT!", "LEVEL " + level + (waveLabel != null && !waveLabel.isEmpty() ? " — " + waveLabel : ""));
    }
}
