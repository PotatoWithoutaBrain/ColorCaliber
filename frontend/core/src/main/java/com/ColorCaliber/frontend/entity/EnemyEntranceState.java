package com.ColorCaliber.frontend.entity;

/**
 * State pattern interface for enemy entrance phases (aerial drop-in and post-landing taunt)
 * before transitioning to active combat AI.
 */
public interface EnemyEntranceState {
    void enter(Enemy enemy);
    void update(Enemy enemy, float delta, Player player);
    void exit(Enemy enemy);
}
