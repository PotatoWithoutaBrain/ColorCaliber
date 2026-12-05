package com.ColorCaliber.frontend.state.boss;

import com.ColorCaliber.frontend.entity.Enemy;
import com.ColorCaliber.frontend.entity.Player;
import com.ColorCaliber.frontend.pool.BulletPool;

/**
 * Strategy pattern interface for modular Boss bullet-hell attack patterns.
 */
public interface BossAttackStrategy {
    void execute(Enemy boss, Player player, BulletPool bulletPool, float arenaWidth, float arenaHeight);
}
