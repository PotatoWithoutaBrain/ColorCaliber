package com.ColorCaliber.frontend.state.wave;

/**
 * State interface for managing enemy wave lifecycle within a round.
 */
public interface WaveState {

    void enter(WaveManager context);

    void update(WaveManager context, float delta);

    void exit(WaveManager context);

    int getWaveNumber();

    int getRemainingToSpawn();

    String getWaveLabel();
}
