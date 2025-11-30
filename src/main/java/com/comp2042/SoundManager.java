package com.comp2042;

import javax.sound.sampled.*;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class SoundManager {

    private static boolean soundsEnabled = true;
    private static double soundVolume = 0.7;
    private static double musicVolume = 0.5;

    // Track current volumes for display purposes
    private static double currentMusicVolume = 0.5;
    private static double currentSoundVolume = 0.7;

    // Updated sound file constants with WAV files instead of MP3
    public static final String SOUND_BACKGROUND = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\backgroundsound.wav";
    public static final String SOUND_DELETE_LINE = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\delete line.wav";
    public static final String SOUND_GAME_OVER = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\gameover.wav";
    public static final String SOUND_LEVEL_UP = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\levelup.wav";
    public static final String SOUND_QUICK_JUMP = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\quick-jump.wav";
    public static final String SOUND_ROTATION = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\rotation.wav";
    public static final String SOUND_TOUCH_FLOOR = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\touch floor.wav";

    // Sound players
    private static Map<String, Clip> wavClips = new HashMap<>();
    private static boolean backgroundMusicPlaying = false;
    private static Thread backgroundMusicThread;
    private static boolean stopBackgroundMusic = false;

    // Background music clip (for WAV files)
    private static Clip backgroundMusicClip;

    static {
        initializeSoundSystem();
    }

    private static void initializeSoundSystem() {
        try {
            System.out.println("Initializing sound system...");

            // Initialize all WAV sound effects including background music and level up
            initializeWavClip(SOUND_BACKGROUND, "Background Music");
            initializeWavClip(SOUND_ROTATION, "Rotation");
            initializeWavClip(SOUND_QUICK_JUMP, "Quick Jump");
            initializeWavClip(SOUND_TOUCH_FLOOR, "Touch Floor");
            initializeWavClip(SOUND_DELETE_LINE, "Delete Line");
            initializeWavClip(SOUND_GAME_OVER, "Game Over");
            initializeWavClip(SOUND_LEVEL_UP, "Level Up");

            // Store background music clip reference
            backgroundMusicClip = wavClips.get(SOUND_BACKGROUND);

            System.out.println("✓ Sound system initialized successfully");
            System.out.println("✓ WAV files loaded: " + wavClips.size());
            System.out.println("✓ All sounds are now using WAV format");

        } catch (Exception e) {
            System.err.println("Error initializing sound system: " + e.getMessage());
        }
    }

    private static void initializeWavClip(String filePath, String soundName) {
        try {
            File soundFile = new File(filePath);
            if (soundFile.exists() && filePath.toLowerCase().endsWith(".wav")) {
                AudioInputStream audioStream = AudioSystem.getAudioInputStream(soundFile);
                Clip clip = AudioSystem.getClip();
                clip.open(audioStream);
                wavClips.put(filePath, clip);
                System.out.println("✓ " + soundName + " WAV loaded: " + getFileName(filePath));
            } else if (!filePath.toLowerCase().endsWith(".wav")) {
                System.out.println("ℹ " + soundName + " is not a WAV file: " + getFileName(filePath));
            } else {
                System.err.println("✗ WAV file not found: " + filePath);
            }
        } catch (Exception e) {
            System.err.println("Error loading WAV sound " + soundName + ": " + e.getMessage());
        }
    }

    /**
     * Play a sound effect once
     */
    public static void playSound(String fileName) {
        if (!soundsEnabled) {
            return;
        }

        try {
            if (soundVolume > 0) {
                Clip clip = wavClips.get(fileName);
                if (clip != null) {
                    // For non-background sounds, play once
                    if (fileName.equals(SOUND_BACKGROUND)) {
                        return; // Background music is handled separately
                    }

                    clip.stop();
                    clip.setFramePosition(0);

                    // Set volume control for the clip
                    FloatControl gainControl = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                    float dB = (float) (Math.log(soundVolume) / Math.log(10.0) * 20.0);
                    gainControl.setValue(dB);

                    clip.start();
                    System.out.println("🔊 Playing WAV: " + getFileName(fileName) + " (Volume: " + (int)(soundVolume * 100) + "%)");
                }
            }
        } catch (Exception e) {
            System.err.println("Error playing sound " + getFileName(fileName) + ": " + e.getMessage());
        }
    }

    /**
     * Play background music on loop
     */
    public static void playBackgroundMusic(String fileName, double volume) {
        if (!soundsEnabled || musicVolume <= 0) return;

        try {
            if (fileName.equals(SOUND_BACKGROUND)) {
                stopBackgroundMusic(); // Stop any existing background music

                Clip clip = wavClips.get(fileName);
                if (clip != null) {
                    // Set volume control for background music
                    FloatControl gainControl = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                    float dB = (float) (Math.log(volume) / Math.log(10.0) * 20.0);
                    gainControl.setValue(dB);

                    clip.loop(Clip.LOOP_CONTINUOUSLY);
                    clip.start();
                    backgroundMusicPlaying = true;
                    System.out.println("🎵 Background music STARTED: " + getFileName(fileName) + " (Volume: " + (int)(volume * 100) + "%)");
                }
            }
        } catch (Exception e) {
            System.err.println("Error playing background music: " + e.getMessage());
        }
    }

    /**
     * Stop background music
     */
    public static void stopBackgroundMusic() {
        try {
            if (backgroundMusicClip != null) {
                backgroundMusicClip.stop();
                backgroundMusicClip.setFramePosition(0);
            }

            backgroundMusicPlaying = false;
            System.out.println("🎵 Background music stopped");
        } catch (Exception e) {
            System.err.println("Error stopping background music: " + e.getMessage());
        }
    }

    /**
     * Pause background music
     */
    public static void pauseBackgroundMusic() {
        try {
            if (backgroundMusicClip != null) {
                backgroundMusicClip.stop();
            }
            backgroundMusicPlaying = false;
            System.out.println("🎵 Background music paused");
        } catch (Exception e) {
            System.err.println("Error pausing background music: " + e.getMessage());
        }
    }

    /**
     * Resume background music
     */
    public static void resumeBackgroundMusic() {
        if (!soundsEnabled || musicVolume <= 0) return;

        try {
            if (backgroundMusicClip != null) {
                backgroundMusicClip.loop(Clip.LOOP_CONTINUOUSLY);
                backgroundMusicClip.start();
                backgroundMusicPlaying = true;
                System.out.println("🎵 Background music resumed");
            }
        } catch (Exception e) {
            System.err.println("Error resuming background music: " + e.getMessage());
        }
    }

    /**
     * Set volume for background music (0.0 to 1.0)
     */
    public static void setMusicVolume(double volume) {
        musicVolume = Math.max(0.0, Math.min(1.0, volume));
        currentMusicVolume = musicVolume;

        try {
            if (backgroundMusicClip != null && backgroundMusicClip.isRunning()) {
                FloatControl gainControl = (FloatControl) backgroundMusicClip.getControl(FloatControl.Type.MASTER_GAIN);
                float dB = (float) (Math.log(musicVolume) / Math.log(10.0) * 20.0);
                gainControl.setValue(dB);
            }
        } catch (Exception e) {
            System.err.println("Error setting music volume: " + e.getMessage());
        }

        System.out.println("🎵 Music volume: " + (int)(musicVolume * 100) + "%");

        // If music is playing and volume is set to 0, stop it
        if (musicVolume <= 0 && backgroundMusicPlaying) {
            stopBackgroundMusic();
        }
        // If music volume > 0 and sounds are enabled, ensure music is playing
        else if (musicVolume > 0 && soundsEnabled && !backgroundMusicPlaying) {
            startGameMusic();
        }
    }

    /**
     * Set volume for sound effects (0.0 to 1.0)
     */
    public static void setSoundVolume(double volume) {
        soundVolume = Math.max(0.0, Math.min(1.0, volume));
        currentSoundVolume = soundVolume;
        System.out.println("🔊 Sound volume: " + (int)(soundVolume * 100) + "%");
    }

    /**
     * Enable or disable all sounds
     */
    public static void setSoundsEnabled(boolean enabled) {
        soundsEnabled = enabled;
        if (!enabled) {
            stopBackgroundMusic();
            System.out.println("🔇 Sounds disabled");
        } else {
            currentMusicVolume = musicVolume;
            currentSoundVolume = soundVolume;
            if (musicVolume > 0) {
                startGameMusic();
            }
            System.out.println("🔊 Sounds enabled");
        }
    }

    /**
     * Check if sounds are enabled
     */
    public static boolean isSoundsEnabled() {
        return soundsEnabled;
    }

    /**
     * Get current music volume for display purposes
     */
    public static double getCurrentMusicVolume() {
        return soundsEnabled ? currentMusicVolume : 0.0;
    }

    /**
     * Get current sound effects volume for display purposes
     */
    public static double getCurrentSoundVolume() {
        return soundsEnabled ? currentSoundVolume : 0.0;
    }

    /**
     * Get the actual music volume setting (even when muted)
     */
    public static double getMusicVolumeSetting() {
        return currentMusicVolume;
    }

    /**
     * Get the actual sound volume setting (even when muted)
     */
    public static double getSoundVolumeSetting() {
        return currentSoundVolume;
    }

    /**
     * Reset all volumes to default values
     */
    public static void resetToDefaultVolumes() {
        currentMusicVolume = 0.5;
        currentSoundVolume = 0.7;
        musicVolume = 0.5;
        soundVolume = 0.7;
        System.out.println("🔄 Volumes reset to defaults");
    }

    /**
     * Increase music volume by specified amount
     */
    public static void increaseMusicVolume(double amount) {
        double newVolume = Math.min(1.0, currentMusicVolume + amount);
        setMusicVolume(newVolume);
    }

    /**
     * Decrease music volume by specified amount
     */
    public static void decreaseMusicVolume(double amount) {
        double newVolume = Math.max(0.0, currentMusicVolume - amount);
        setMusicVolume(newVolume);
    }

    /**
     * Increase sound effects volume by specified amount
     */
    public static void increaseSoundVolume(double amount) {
        double newVolume = Math.min(1.0, currentSoundVolume + amount);
        setSoundVolume(newVolume);
    }

    /**
     * Decrease sound effects volume by specified amount
     */
    public static void decreaseSoundVolume(double amount) {
        double newVolume = Math.max(0.0, currentSoundVolume - amount);
        setSoundVolume(newVolume);
    }

    /**
     * Toggle mute/unmute and return new state
     */
    public static boolean toggleMute() {
        setSoundsEnabled(!soundsEnabled);
        return soundsEnabled;
    }

    /**
     * Convenience methods for specific game events
     */
    public static void playRotationSound() {
        playSound(SOUND_ROTATION);
    }

    public static void playMoveSound() {
        playSound(SOUND_QUICK_JUMP);
    }

    public static void playLandingSound() {
        playSound(SOUND_TOUCH_FLOOR);
    }

    public static void playLineClearSound() {
        playSound(SOUND_DELETE_LINE);
    }

    public static void playLevelUpSound() {
        playSound(SOUND_LEVEL_UP);
    }

    public static void playGameOverSound() {
        playSound(SOUND_GAME_OVER);
    }

    /**
     * Start game background music
     */
    public static void startGameMusic() {
        if (soundsEnabled && musicVolume > 0) {
            playBackgroundMusic(SOUND_BACKGROUND, musicVolume);
        }
    }

    /**
     * Print current sound settings for debugging
     */
    public static void printSoundSettings() {
        System.out.println("=== Sound Settings ===");
        System.out.println("Sounds Enabled: " + soundsEnabled);
        System.out.println("Music Volume: " + String.format("%.0f%%", currentMusicVolume * 100));
        System.out.println("Sound Volume: " + String.format("%.0f%%", currentSoundVolume * 100));
        System.out.println("Background Music Playing: " + backgroundMusicPlaying);
        System.out.println("WAV Sounds Loaded: " + wavClips.size());
        System.out.println("======================");
    }

    /**
     * Check if background music is currently playing
     */
    public static boolean isBackgroundMusicPlaying() {
        return backgroundMusicPlaying;
    }

    /**
     * Get the status of background music
     */
    public static String getBackgroundMusicStatus() {
        return backgroundMusicPlaying ? "Playing" : "Stopped";
    }

    /**
     * Helper method to extract filename from full path
     */
    private static String getFileName(String fullPath) {
        return fullPath.substring(fullPath.lastIndexOf("\\") + 1);
    }

    /**
     * Clean up sound players when application exits
     */
    public static void cleanup() {
        try {
            stopBackgroundMusic();

            for (Clip clip : wavClips.values()) {
                if (clip != null) {
                    clip.stop();
                    clip.close();
                }
            }
            wavClips.clear();
            System.out.println("🧹 Sound manager cleaned up");
        } catch (Exception e) {
            System.err.println("Error during cleanup: " + e.getMessage());
        }
    }
}