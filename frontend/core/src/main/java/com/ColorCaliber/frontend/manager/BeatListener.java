package com.ColorCaliber.frontend.manager;

/**
 * Observer interface for game systems that react to the music's beat.
 */
public interface BeatListener {
    /**
     * Called each time a beat occurs in the current track.
     *
     *
     */
    void onBeat(int beatIndex);
}
