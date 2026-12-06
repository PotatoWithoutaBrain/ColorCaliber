package com.ColorCaliber.frontend.state.boss;

import com.ColorCaliber.frontend.entity.Enemy;
import com.ColorCaliber.frontend.entity.Player;
import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.manager.GameManager;
import com.ColorCaliber.frontend.pool.BulletPool;

/**
 * Boss Phase 2 (< 50% HP, Enraged):
 * Faster tempo, overlapping layered bullet patterns via {@link CompositeAttackStrategy},
 * and multi-droplet Level 3 water ripples across the isometric floor grid.
 */
public class BossPhaseTwoEnragedState implements BossPhaseState {

    private static final float ATTACK_INTERVAL = 1.05f;
    private static final float RIPPLE_INTERVAL = 3.8f;

    private final CompositeAttackStrategy layeredComboA;
    private final CompositeAttackStrategy layeredComboB;
    private int comboToggle;
    private float attackTimer;
    private float rippleTimer;
    private int rippleSetIndex;

    public BossPhaseTwoEnragedState() {
        this.layeredComboA = new CompositeAttackStrategy(true)
            .addStrategy(CompositeAttackStrategy.circularRing(16, 225f))
            .addStrategy(CompositeAttackStrategy.aimedBurstVolley());

        this.layeredComboB = new CompositeAttackStrategy(true)
            .addStrategy(CompositeAttackStrategy.omnidroidFan(7, 275f))
            .addStrategy(CompositeAttackStrategy.spiralArms(8, 240f));

        this.comboToggle = 0;
        this.attackTimer = 0.65f;
        this.rippleTimer = 1.6f;
        this.rippleSetIndex = 0;
    }

    @Override
    public void enter(Enemy boss) {
        this.attackTimer = 0.65f;
        this.rippleTimer = 1.6f;
        GameManager gm = GameManager.getInstance();
        gm.showNotification("BOSS ENRAGED! PHASE 2 — OVERDRIVE!", 2.8f);
        gm.getGridArena().triggerStageSynthwaveFlash(0.45f);
        AudioManager.getInstance().playBossEnrageSound();
    }

    @Override
    public void update(Enemy boss, float delta, Player player, BulletPool bulletPool,
                       float arenaWidth, float arenaHeight, GameManager gameManager) {
        attackTimer -= delta;
        if (attackTimer <= 0f) {
            if (comboToggle % 2 == 0) {
                layeredComboA.execute(boss, player, bulletPool, arenaWidth, arenaHeight);
            } else {
                layeredComboB.execute(boss, player, bulletPool, arenaWidth, arenaHeight);
            }
            comboToggle++;
            AudioManager.getInstance().playBossShootSound();
            attackTimer = ATTACK_INTERVAL;
        }

        rippleTimer -= delta;
        if (rippleTimer <= 0f) {
            // Multi-droplet ripples: center + opposing corners
            if (rippleSetIndex % 2 == 0) {
                new TriggerWaterDropletRippleCommand(9, 9).execute(gameManager);
                new TriggerWaterDropletRippleCommand(4, 14).execute(gameManager);
            } else {
                new TriggerWaterDropletRippleCommand(14, 4).execute(gameManager);
                new TriggerWaterDropletRippleCommand(4, 4).execute(gameManager);
            }
            AudioManager.getInstance().playBossRippleSound();
            rippleSetIndex++;
            rippleTimer = RIPPLE_INTERVAL;
        }
    }

    @Override
    public int getPhaseNumber() {
        return 2;
    }
}
