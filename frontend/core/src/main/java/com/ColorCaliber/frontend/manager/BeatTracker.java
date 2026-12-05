package com.ColorCaliber.frontend.manager;

import java.util.ArrayList;
import java.util.List;

/**
 * Subject/Publisher in the Observer pattern that tracks song beats using
 * AudioManager's live music playback position and notifies registered BeatListeners.
 */
public class BeatTracker {
    private static final float LOOP_WRAP_THRESHOLD = 0.1f;

    private final List<BeatListener> listeners;
    private float bpm;
    private int subdivisionsPerBeat;
    private float secondsPerStep;
    private float offsetSeconds;

    private int lastSongBeat;
    private float lastMusicPos;
    private float fallbackTimer;
    private int totalBeatCount;

    public BeatTracker(float bpm) {
        this(bpm, 1, 0f);
    }

    public BeatTracker(float bpm, float offsetSeconds) {
        this(bpm, 1, offsetSeconds);
    }

    public BeatTracker(float bpm, int subdivisionsPerBeat, float offsetSeconds) {
        this.listeners = new ArrayList<BeatListener>();
        this.subdivisionsPerBeat = Math.max(1, subdivisionsPerBeat);
        this.offsetSeconds = offsetSeconds;
        this.totalBeatCount = 0;
        setBpm(bpm);
    }

    public void addListener(BeatListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void removeListener(BeatListener listener) {
        listeners.remove(listener);
    }

    /**
     * Updates the tempo and re-anchors beat tracking so changing levels
     * does not trigger a burst of catch-up beats.
     */
    public void setBpm(float bpm) {
        if (bpm <= 0f) {
            return;
        }
        this.bpm = bpm;
        recalculateStepDuration();
        resetSyncAnchor();
    }

    /**
     * Sets how many steps fire per beat (1 = quarter notes, 2 = eighth notes / half-beats, 4 = sixteenth notes).
     */
    public void setSubdivisionsPerBeat(int subdivisionsPerBeat) {
        if (subdivisionsPerBeat < 1) {
            return;
        }
        this.subdivisionsPerBeat = subdivisionsPerBeat;
        recalculateStepDuration();
        resetSyncAnchor();
    }

    private void recalculateStepDuration() {
        this.secondsPerStep = (60f / this.bpm) / this.subdivisionsPerBeat;
    }

    public void setOffsetSeconds(float offsetSeconds) {
        this.offsetSeconds = offsetSeconds;
        resetSyncAnchor();
    }

    public void resetSyncAnchor() {
        this.lastSongBeat = -1;
        this.lastMusicPos = -1f;
        this.fallbackTimer = 0f;
    }

    /**
     * Advances beat tracking for the current frame and notifies all listeners
     * whenever one or more beat steps have occurred.
     */
    public void update(float delta, AudioManager audioManager) {
        if (audioManager != null && audioManager.isMusicPlaying()) {
            fallbackTimer = 0f;
            float pos = audioManager.getMusicPosition();

            // Detect looping track wrapping back to the beginning
            if (lastMusicPos >= 0f && pos < lastMusicPos - LOOP_WRAP_THRESHOLD) {
                lastSongBeat = -1;
            }
            lastMusicPos = pos;

            float adjusted = pos - offsetSeconds;
            if (adjusted < 0f) {
                return;
            }

            int currentSongBeat = (int) Math.floor(adjusted / secondsPerStep);
            if (lastSongBeat == -1) {
                // Anchor to the current song step on the first frame after reset/BPM change
                lastSongBeat = currentSongBeat;
                return;
            }

            if (currentSongBeat > lastSongBeat) {
                int beatsPassed = currentSongBeat - lastSongBeat;
                lastSongBeat = currentSongBeat;
                for (int i = 0; i < beatsPassed; i++) {
                    totalBeatCount++;
                    notifyListeners(totalBeatCount);
                }
            }
        } else {
            // Fallback to delta time if music is unavailable or not playing
            lastMusicPos = -1f;
            lastSongBeat = -1;
            fallbackTimer += delta;
            while (fallbackTimer >= secondsPerStep) {
                fallbackTimer -= secondsPerStep;
                totalBeatCount++;
                notifyListeners(totalBeatCount);
            }
        }
    }

    private void notifyListeners(int beatIndex) {
        // Iterate over a snapshot so listeners can safely unsubscribe during onBeat
        List<BeatListener> snapshot = new ArrayList<BeatListener>(listeners);
        for (int i = 0; i < snapshot.size(); i++) {
            snapshot.get(i).onBeat(beatIndex, bpm);
        }
    }

    public float getBpm() {
        return bpm;
    }

    public int getSubdivisionsPerBeat() {
        return subdivisionsPerBeat;
    }

    public float getSecondsPerBeat() {
        return 60f / bpm;
    }

    public float getSecondsPerStep() {
        return secondsPerStep;
    }

    public int getTotalBeatCount() {
        return totalBeatCount;
    }
}
