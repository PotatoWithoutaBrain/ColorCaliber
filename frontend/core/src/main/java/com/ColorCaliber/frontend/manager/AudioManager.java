package com.ColorCaliber.frontend.manager;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.utils.Disposable;

import java.util.HashMap;
import java.util.Map;

/**
 * Handles sound effects and background music across the game.
 * Implemented as a singleton so any entity or manager can trigger audio
 * without having to pass references everywhere.
 */
public class AudioManager implements Disposable {

    private static AudioManager instance;

    // Cache loaded sounds so we don't hit the disk or reload them every time they play
    private final Map<String, Sound> soundCache;
    private Music currentMusic;
    private String currentMusicPath;

    private float sfxVolume = 1.0f;
    private float musicVolume = 0.6f;
    private boolean sfxMuted = false;
    private boolean musicMuted = false;

    private AudioManager() {
        soundCache = new HashMap<String, Sound>();
    }

    public static synchronized AudioManager getInstance() {
        if (instance == null) {
            instance = new AudioManager();
        }
        return instance;
    }

    // --- Sound Effects ---

    /**
     * Looks up a sound in our cache, or loads it if it's the first time being played.
     * If the audio file doesn't exist in assets yet, we fail quietly so the game doesn't crash.
     */
    private Sound getOrLoadSound(String internalPath) {
        if (soundCache.containsKey(internalPath)) {
            return soundCache.get(internalPath);
        }

        if (Gdx.files == null || !Gdx.files.internal(internalPath).exists()) {
            // Audio file hasn't been added to assets yet, skip it for now
            return null;
        }

        try {
            Sound sound = Gdx.audio.newSound(Gdx.files.internal(internalPath));
            soundCache.put(internalPath, sound);
            return sound;
        } catch (Exception e) {
            Gdx.app.error("AudioManager", "Failed to load sound: " + internalPath, e);
            return null;
        }
    }

    public void playSound(String internalPath) {
        playSound(internalPath, 1.0f);
    }

    public void playSound(String internalPath, float volumeMultiplier) {
        playSound(internalPath, volumeMultiplier, 1.0f);
    }

    public void playSound(String internalPath, float volumeMultiplier, float pitch) {
        if (sfxMuted) return;

        Sound sound = getOrLoadSound(internalPath);
        if (sound != null) {
            sound.play(sfxVolume * volumeMultiplier, pitch, 0f);
        }
    }

    private void playSoundWithFallback(String primaryPath, String fallbackPath, float volumeMultiplier, float fallbackPitch) {
        if (sfxMuted) return;

        Sound primary = getOrLoadSound(primaryPath);
        if (primary != null) {
            primary.play(sfxVolume * volumeMultiplier, 1.0f, 0f);
            return;
        }
        Sound fallback = getOrLoadSound(fallbackPath);
        if (fallback != null) {
            fallback.play(sfxVolume * volumeMultiplier, fallbackPitch, 0f);
        }
    }

    // Quick helpers for frequent gameplay events

    public void playShootSound() {
        playSound("sounds/shoot.wav", 0.1f);
    }

    public void playDodgeRollSound() {
        playSound("sounds/dodge_roll.wav", 0.5f);
    }

    public void playEnemyHitSound() {
        playSound("sounds/enemy_hit.wav", 0.6f);
    }

    public void playEnemyDeathSound() {
        playSound("sounds/enemy_death.wav", 0.8f);
    }

    public void playPlayerHurtSound() {
        playSound("sounds/player_hurt.wav", 0.9f);
    }

    public void playPlayerDeathSound() {
        playSoundWithFallback("sounds/player_death.wav", "sounds/player_hurt.wav", 1.0f, 0.65f);
    }

    public void playBluePointCollectSound() {
        playSound("sounds/pickup.wav", 0.8f);
    }

    public void playUpgradeSound() {
        playSound("sounds/upgrade.wav", 1.0f);
    }

    // Enemy & Boss attack SFX (uses dedicated .wav if present, otherwise pitch-shifted existing SFX)

    public void playEnemy1ShootSound() {
        playSoundWithFallback("sounds/enemy_1_shoot.wav", "sounds/shoot.wav", 0.08f, 0.78f);
    }

    public void playEnemy2CircleSound() {
        playSoundWithFallback("sounds/enemy_2_circle.wav", "sounds/dodge_roll.wav", 0.35f, 1.25f);
    }

    public void playEnemy2BurstSound() {
        playSoundWithFallback("sounds/enemy_2_burst.wav", "sounds/shoot.wav", 0.08f, 1.35f);
    }

    public void playEnemy3ChargeSound() {
        playSoundWithFallback("sounds/enemy_3_charge.wav", "sounds/pickup.wav", 0.35f, 0.70f);
    }

    public void playEnemy3LaserSound() {
        playSoundWithFallback("sounds/enemy_3_laser.wav", "sounds/dodge_roll.wav", 0.50f, 0.65f);
    }

    public void playEnemy4ShootSound() {
        playSoundWithFallback("sounds/enemy_4_shoot.wav", "sounds/shoot.wav", 0.12f, 0.58f);
    }

    public void playEnemy4Phase2Sound() {
        playSoundWithFallback("sounds/enemy_4_phase2.wav", "sounds/upgrade.wav", 0.85f, 0.70f);
    }

    public void playBossShootSound() {
        playSoundWithFallback("sounds/boss_shoot.wav", "sounds/shoot.wav", 0.14f, 0.52f);
    }

    public void playBossRippleSound() {
        playSoundWithFallback("sounds/boss_ripple.wav", "sounds/dodge_roll.wav", 0.45f, 0.55f);
    }

    public void playBossEnrageSound() {
        playSoundWithFallback("sounds/boss_enrage.wav", "sounds/upgrade.wav", 1.0f, 0.60f);
    }

    // --- Background Music ---

    public void playLevelMusic() {
        playLevelMusic(1);
    }

    public void playLevelMusic(int level) {
        int clampedLevel = Math.max(1, Math.min(GameManager.MAX_ROUNDS, level));
        String internalPath = "music/BGM_Level_" + clampedLevel + ".mp3";
        String fallbackPath = "BGM_Level_" + clampedLevel + ".mp3";
        if (Gdx.files != null && Gdx.files.internal(internalPath).exists()) {
            playMusic(internalPath, true);
        } else if (Gdx.files != null && Gdx.files.internal(fallbackPath).exists()) {
            playMusic(fallbackPath, true);
        } else {
            playMusic("music/BGM_Level_4.mp3", true);
        }
    }

    public void playMusic(String internalPath, boolean loop) {
        if (internalPath == null) return;

        // If the same track is already playing, let it keep playing
        if (internalPath.equals(currentMusicPath) && currentMusic != null && currentMusic.isPlaying()) {
            return;
        }

        stopMusic();

        if (Gdx.files == null || !Gdx.files.internal(internalPath).exists()) {
            return;
        }

        try {
            currentMusic = Gdx.audio.newMusic(Gdx.files.internal(internalPath));
            currentMusicPath = internalPath;
            currentMusic.setLooping(loop);
            currentMusic.setVolume(musicMuted ? 0f : musicVolume);
            currentMusic.play();
        } catch (Exception e) {
            Gdx.app.error("AudioManager", "Failed to play music: " + internalPath, e);
            currentMusic = null;
            currentMusicPath = null;
        }
    }

    public void stopMusic() {
        if (currentMusic != null) {
            currentMusic.stop();
            currentMusic.dispose();
            currentMusic = null;
            currentMusicPath = null;
        }
    }

    public void pauseMusic() {
        if (currentMusic != null && currentMusic.isPlaying()) {
            currentMusic.pause();
        }
    }

    public void resumeMusic() {
        if (currentMusic != null && !currentMusic.isPlaying() && !musicMuted) {
            currentMusic.play();
        }
    }

    public boolean isMusicPlaying() {
        return currentMusic != null && currentMusic.isPlaying();
    }

    public float getMusicPosition() {
        return currentMusic != null ? currentMusic.getPosition() : 0f;
    }

    // --- Volume & Settings ---

    public void setSfxVolume(float volume) {
        this.sfxVolume = Math.max(0f, Math.min(1f, volume));
    }

    public void setMusicVolume(float volume) {
        this.musicVolume = Math.max(0f, Math.min(1f, volume));
        if (currentMusic != null && !musicMuted) {
            currentMusic.setVolume(this.musicVolume);
        }
    }

    public void toggleMute() {
        setMuted(!sfxMuted);
    }

    public void setMuted(boolean muted) {
        this.sfxMuted = muted;
        this.musicMuted = muted;
        if (currentMusic != null) {
            currentMusic.setVolume(muted ? 0f : musicVolume);
        }
    }

    public boolean isMuted() {
        return sfxMuted;
    }

    // --- Cleanup ---

    @Override
    public void dispose() {
        // Free native audio buffers to prevent OpenAL memory leaks
        for (Sound sound : soundCache.values()) {
            if (sound != null) {
                sound.dispose();
            }
        }
        soundCache.clear();

        if (currentMusic != null) {
            currentMusic.stop();
            currentMusic.dispose();
            currentMusic = null;
            currentMusicPath = null;
        }
    }
}
