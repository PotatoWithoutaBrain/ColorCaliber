package com.ColorCaliber.frontend.state.pacing;

import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.manager.GameManager;
import com.badlogic.gdx.math.MathUtils;

/**
 * 5.0-second high-tension Boss transition state before the Boss drops into Level 5:
 * - Strobes the raised dot-matrix walls in flashing crimson warning lights
 * - Escalates camera micro-shakes
 * - Pulses crimson warning ripples across the floor grid and a red screen-edge vignette
 * - Triggers a WARNING banner via HudEventListener and audio tension pulses
 * - At 5.0s, transitions to EnemyDropIntroState for the Boss drop-in + taunt
 */
public class BossWarningIntroState implements LevelIntroState {

    public static final float WARNING_DURATION = 5.0f;

    private float elapsed;
    private float pulseTimer;

    @Override
    public void enter(LevelPacingController context) {
        this.elapsed = 0f;
        this.pulseTimer = 0f;

        GameManager gm = context.getGameManager();
        gm.updateWaveCountdownText("WARNING: BOSS INBOUND!");
        if (gm.getHudListener() != null) {
            gm.getHudListener().onTriggerBanner("WARNING", "BOSS APPROACHING — BRACE YOURSELF!");
        }
        gm.getGridArena().getDotMatrixWalls().setBossWarningActive(true);
        gm.getGridArena().getDotMatrixWalls().setBossWarningProgress(0f);
        AudioManager.getInstance().playUpgradeSound();
    }

    @Override
    public void update(LevelPacingController context, float delta) {
        elapsed += delta;
        pulseTimer += delta;

        float progress = MathUtils.clamp(elapsed / WARNING_DURATION, 0f, 1f);
        GameManager gm = context.getGameManager();

        // Escalating camera micro-shake (1.5 -> 7.5 px)
        float shake = MathUtils.lerp(1.5f, 7.5f, progress * progress);
        gm.setCameraShakeIntensity(shake);

        // Strobe raised walls and screen-edge crimson vignette
        gm.getGridArena().getDotMatrixWalls().setBossWarningProgress(progress);
        float strobe = 0.45f + 0.55f * Math.abs(MathUtils.sin(elapsed * (5.5f + progress * 8.0f)));
        context.setBossWarningIntensity(strobe * (0.40f + 0.60f * progress));

        // Non-lethal crimson warning ripples across the floor grid
        gm.getGridArena().updateBossWarningRipple(elapsed);

        // Periodic tension pulse
        float pulseInterval = MathUtils.lerp(1.1f, 0.45f, progress);
        if (pulseTimer >= pulseInterval) {
            pulseTimer = 0f;
            gm.getGridArena().triggerStageSynthwaveFlash(0.22f);
        }

        if (elapsed >= WARNING_DURATION) {
            context.setState(new EnemyDropIntroState());
        }
    }

    @Override
    public void onBeat(LevelPacingController context, int beatIndex, float bpm) {
        context.getGameManager().getGridArena().triggerStageSynthwaveFlash(0.20f);
    }

    @Override
    public void exit(LevelPacingController context) {
        GameManager gm = context.getGameManager();
        gm.setCameraShakeIntensity(0f);
        gm.getGridArena().getDotMatrixWalls().setBossWarningActive(false);
        gm.getGridArena().clearBossWarningRipple();
        context.setBossWarningIntensity(0f);
    }

    @Override
    public boolean isCombatActive() {
        return false;
    }

    @Override
    public String getPhaseLabel() {
        return "BOSS_WARNING";
    }
}
