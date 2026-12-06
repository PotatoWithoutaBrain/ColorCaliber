package com.ColorCaliber.frontend.entity;

/**
 * Enumerates all distinct projectile visual styles for player weapons (Part 3 sheets,
 * each gun in a different color) and enemy tiers (Part 4 sheets only).
 */
public enum BulletStyle {
    // Player Weapons — Part 3 (different color per gun)
    PLAYER_GUN(true, 1.35f, 0f),          // Part 3B Cyan neon bolt/orb
    PLAYER_SMG(true, 1.05f, 0f),          // Part 3B Neon Green rapid needle/dart
    PLAYER_SHOTGUN(true, 1.45f, 0f),      // Part 3A Gold/Orange chunky spread shard
    PET_FARREL(true, 1.40f, 0f),          // Part 3C Lavender/Violet companion plasma bolt

    // Enemy Tiers — Part 4 ONLY
    ENEMY_BASIC(false, 1.15f, 220f),      // Part 4A Crimson energy ring/orb (Enemy 1)
    ENEMY_TYPE_2(false, 1.25f, 260f),     // Part 4A Purple swirling core (Enemy 2)
    ENEMY_TYPE_3(false, 1.35f, 180f),     // Part 4A Orange hollow-core ring (Enemy 3)
    ENEMY_MINIBOSS(false, 1.65f, 300f),   // Part 4A Fiery Orange/Red plasma star (Enemy 4 Omnidroid)
    ENEMY_BOSS(false, 1.95f, 240f),       // Part 4A Magenta/Crimson menacing plasma star (Boss)
    ENEMY_BOSS_ORB(false, 1.85f, -260f);  // Part 4A Crimson/Gold swirling energy orb (Boss secondary)

    private final boolean directionalRotation;
    private final float renderScale;
    private final float spinDegreesPerSec;

    BulletStyle(boolean directionalRotation, float renderScale, float spinDegreesPerSec) {
        this.directionalRotation = directionalRotation;
        this.renderScale = renderScale;
        this.spinDegreesPerSec = spinDegreesPerSec;
    }

    public boolean usesDirectionalRotation() {
        return directionalRotation;
    }

    public float getRenderScale() {
        return renderScale;
    }

    public float getSpinDegreesPerSec() {
        return spinDegreesPerSec;
    }
}
