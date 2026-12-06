package com.ColorCaliber.frontend.state.boss;

import com.ColorCaliber.frontend.entity.Enemy;
import com.ColorCaliber.frontend.entity.Player;
import com.ColorCaliber.frontend.manager.AudioManager;
import com.ColorCaliber.frontend.manager.GameManager;
import com.ColorCaliber.frontend.pool.BulletPool;

/**
 * Boss Phase 1 (100% - 50% HP):
 * Cycles through all shooting patterns via {@link CompositeAttackStrategy} and
 * periodically triggers a single-origin Level 3 water droplet ripple at the center.
 */
public class BossPhaseOneState implements BossPhaseState {

    private static final float ATTACK_INTERVAL = 1.40f;
    private static final float RIPPLE_INTERVAL = 4.6f;

    private final CompositeAttackStrategy attackSequencer;
    private float attackTimer;
    private float rippleTimer;

    public BossPhaseOneState() {
        this.attackSequencer = new CompositeAttackStrategy(false)
            .addStrategy(CompositeAttackStrategy.circularRing(16, 205f))
            .addStrategy(CompositeAttackStrategy.omnidroidFan(7, 255f))
            .addStrategy(CompositeAttackStrategy.spiralArms(6, 230f))
            .addStrategy(CompositeAttackStrategy.aimedBurstVolley())
            .addStrategy(CompositeAttackStrategy.aimedOrbShot());
        this.attackTimer = 0.9f;
        this.rippleTimer = 2.8f;
    }

    @Override
    public void enter(Enemy boss) {
        this.attackTimer = 0.9f;
        this.rippleTimer = 2.8f;
    }

    @Override
    public void update(Enemy boss, float delta, Player player, BulletPool bulletPool,
                       float arenaWidth, float arenaHeight, GameManager gameManager) {
        attackTimer -= delta;
        if (attackTimer <= 0f) {
            attackSequencer.execute(boss, player, bulletPool, arenaWidth, arenaHeight);
            AudioManager.getInstance().playBossShootSound();
            attackTimer = ATTACK_INTERVAL;
        }

        rippleTimer -= delta;
        if (rippleTimer <= 0f) {
            new TriggerWaterDropletRippleCommand(9, 9).execute(gameManager);
            AudioManager.getInstance().playBossRippleSound();
            rippleTimer = RIPPLE_INTERVAL;
        }
    }

    @Override
    public int getPhaseNumber() {
        return 1;
    }
}
