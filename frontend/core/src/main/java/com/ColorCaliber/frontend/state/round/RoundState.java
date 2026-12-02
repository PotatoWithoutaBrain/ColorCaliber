package com.ColorCaliber.frontend.state.round;

/**
 * State interface for managing round progression and round-specific configuration.
 */
public interface RoundState {

    void enter(RoundManager context, boolean triggerWallBanner);

    void update(RoundManager context, float delta);

    void exit(RoundManager context);

    void onRoundCleared(RoundManager context);

    int getRoundNumber();

    float getBpm();

    String getMusicPath();

    boolean shouldActivateWallShips();

    String getAdvanceNotification();

    float getAdvanceNotificationDuration();

    String getJumpNotification();

    float getJumpNotificationDuration();
}
