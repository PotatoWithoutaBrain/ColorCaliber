package com.ColorCaliber.frontend.state.tutorial;

/**
 * Observer interface allowing gameplay entities (such as {@code Player} and tutorial props)
 * to notify {@link TutorialState} of completed tutorial actions without coupling to UI code.
 */
public interface TutorialEventListener {

    void onPlayerMoved(float distanceMoved);

    void onPlayerShot(String weaponName);

    void onWeaponSwitched(String weaponName);

    void onPlayerDashed();

    void onTutorialDiamondCollected(int totalCollected);

    void onDummyHit(float damage, boolean destroyed);
}
