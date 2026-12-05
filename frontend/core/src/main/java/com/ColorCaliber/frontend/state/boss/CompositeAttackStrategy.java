package com.ColorCaliber.frontend.state.boss;

import com.ColorCaliber.frontend.entity.BulletStyle;
import com.ColorCaliber.frontend.entity.Enemy;
import com.ColorCaliber.frontend.entity.Player;
import com.ColorCaliber.frontend.pool.BulletPool;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Composite pattern implementation combining multiple {@link BossAttackStrategy} modules.
 * Can execute child strategies either in round-robin rotation (Phase 1) or layered
 * simultaneously (Phase 2 Enraged).
 */
public class CompositeAttackStrategy implements BossAttackStrategy {

    private final List<BossAttackStrategy> strategies = new ArrayList<BossAttackStrategy>();
    private final boolean layeredMode;
    private int rotationIndex = 0;

    public CompositeAttackStrategy(boolean layeredMode) {
        this.layeredMode = layeredMode;
    }

    public CompositeAttackStrategy addStrategy(BossAttackStrategy strategy) {
        if (strategy != null) {
            strategies.add(strategy);
        }
        return this;
    }

    @Override
    public void execute(Enemy boss, Player player, BulletPool bulletPool, float arenaWidth, float arenaHeight) {
        if (strategies.isEmpty()) {
            return;
        }
        if (layeredMode) {
            for (int i = 0; i < strategies.size(); i++) {
                strategies.get(i).execute(boss, player, bulletPool, arenaWidth, arenaHeight);
            }
        } else {
            BossAttackStrategy next = strategies.get(rotationIndex % strategies.size());
            rotationIndex++;
            next.execute(boss, player, bulletPool, arenaWidth, arenaHeight);
        }
    }

    // --- Concrete Reusable Attack Strategies covering every pattern in ColorCaliber ---

    public static BossAttackStrategy aimedOrbShot() {
        final Color color = new Color(1.0f, 0.20f, 0.35f, 1f);
        return new BossAttackStrategy() {
            @Override
            public void execute(Enemy boss, Player player, BulletPool pool, float aw, float ah) {
                float cx = boss.getCenterX();
                float cy = boss.getCenterY();
                float angle = MathUtils.atan2(player.getCenterY() - cy, player.getCenterX() - cx);
                pool.spawnBullet(cx, cy, 12f, angle, 280f, 20f, false, color, BulletStyle.ENEMY_BOSS, aw, ah);
            }
        };
    }

    public static BossAttackStrategy aimedBurstVolley() {
        final Color color = new Color(0.92f, 0.25f, 1.0f, 1f);
        return new BossAttackStrategy() {
            @Override
            public void execute(Enemy boss, Player player, BulletPool pool, float aw, float ah) {
                float cx = boss.getCenterX();
                float cy = boss.getCenterY();
                float baseAngle = MathUtils.atan2(player.getCenterY() - cy, player.getCenterX() - cx);
                float spread = 9f * MathUtils.degreesToRadians;
                for (int i = -1; i <= 1; i++) {
                    pool.spawnBullet(cx, cy, 11f, baseAngle + i * spread, 265f, 18f,
                        false, color, BulletStyle.ENEMY_BOSS_ORB, aw, ah);
                }
            }
        };
    }

    public static BossAttackStrategy circularRing(final int bulletCount, final float speed) {
        final Color color = new Color(1.0f, 0.85f, 0.22f, 1f);
        return new BossAttackStrategy() {
            private float angleOffset = 0f;

            @Override
            public void execute(Enemy boss, Player player, BulletPool pool, float aw, float ah) {
                float cx = boss.getCenterX();
                float cy = boss.getCenterY();
                float step = MathUtils.PI2 / bulletCount;
                for (int i = 0; i < bulletCount; i++) {
                    pool.spawnBullet(cx, cy, 11f, angleOffset + i * step, speed, 18f,
                        false, color, BulletStyle.ENEMY_BOSS_ORB, aw, ah);
                }
                angleOffset += step * 0.5f;
            }
        };
    }

    public static BossAttackStrategy omnidroidFan(final int fanCount, final float speed) {
        final Color color = new Color(1.0f, 0.52f, 0.14f, 1f);
        return new BossAttackStrategy() {
            @Override
            public void execute(Enemy boss, Player player, BulletPool pool, float aw, float ah) {
                float cx = boss.getCenterX();
                float cy = boss.getCenterY();
                float baseAngle = MathUtils.atan2(player.getCenterY() - cy, player.getCenterX() - cx);
                int half = fanCount / 2;
                float spread = 10f * MathUtils.degreesToRadians;
                for (int i = -half; i <= half; i++) {
                    pool.spawnBullet(cx, cy, 12f, baseAngle + i * spread, speed, 20f,
                        false, color, BulletStyle.ENEMY_BOSS, aw, ah);
                }
            }
        };
    }

    public static BossAttackStrategy spiralArms(final int armCount, final float speed) {
        final Color color = new Color(1.0f, 0.16f, 0.42f, 1f);
        return new BossAttackStrategy() {
            private float spiralAngle = 0f;

            @Override
            public void execute(Enemy boss, Player player, BulletPool pool, float aw, float ah) {
                float cx = boss.getCenterX();
                float cy = boss.getCenterY();
                float baseAngle = MathUtils.atan2(player.getCenterY() - cy, player.getCenterX() - cx);
                float step = MathUtils.PI2 / armCount;
                for (int i = 0; i < armCount; i++) {
                    pool.spawnBullet(cx, cy, 11f, baseAngle + spiralAngle + i * step, speed, 18f,
                        false, color, BulletStyle.ENEMY_BOSS_ORB, aw, ah);
                }
                spiralAngle += 0.38f;
            }
        };
    }
}
