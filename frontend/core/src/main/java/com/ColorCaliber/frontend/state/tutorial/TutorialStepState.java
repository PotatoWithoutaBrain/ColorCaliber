package com.ColorCaliber.frontend.state.tutorial;

/**
 * State interface for sequential phases within {@link TutorialState}
 * (including {@link PlayerSlowSpawnState} and interactive mechanic steps).
 */
public interface TutorialStepState {

    void enter(TutorialState context);

    void update(TutorialState context, float delta);

    void handleInput(TutorialState context);

    void exit(TutorialState context);

    default boolean allowPlayerMovement() {
        return true;
    }

    default boolean allowPlayerShooting() {
        return true;
    }

    default boolean allowPlayerDash() {
        return true;
    }

    default boolean allowWeaponSwitch() {
        return false;
    }

    default void onPlayerMoved(TutorialState context, float distanceMoved) {
    }

    default void onPlayerShot(TutorialState context, String weaponName) {
    }

    default void onWeaponSwitched(TutorialState context, String weaponName) {
    }

    default void onPlayerDashed(TutorialState context) {
    }

    default void onTutorialDiamondCollected(TutorialState context, int totalCollected) {
    }

    default void onDummyHit(TutorialState context, float damage, boolean destroyed) {
    }
}
