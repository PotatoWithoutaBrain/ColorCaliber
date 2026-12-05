package com.ColorCaliber.frontend.manager;

/**
 * Observer interface for game systems that react to the music's beat.
 */
public interface BeatListener {
    /**
     * Called each time a beat occurs in the current track.
     */
    void onBeat(int beatIndex);

    /**
     * Beat callback including the current tempo in BPM.
     * Defaults to delegating to {@link #onBeat(int)} for backwards compatibility.
     */
    default void onBeat(int beatIndex, float bpm) {
        onBeat(beatIndex);
    }
}
