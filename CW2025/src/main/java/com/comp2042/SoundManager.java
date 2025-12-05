package com.comp2042;

import javax.sound.sampled.*;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * SoundManager class handles all audio functionality for the Tetris game.
 * Manages background music, sound effects, volume controls, and audio state.
 * Supports both WAV and MP3 audio formats with fallback mechanisms.
 * Provides methods for playing, pausing, and controlling various game sounds.
 */
public class SoundManager {

    // Sound control flags and volume settings
    private static boolean soundsEnabled = true;            // Master sound toggle
    private static double soundVolume = 0.7;               // Sound effects volume level (0.0 to 1.0)
    private static double musicVolume = 0.5;               // Background music volume level (0.0 to 1.0)
    private static double currentMusicVolume = 0.5;        // Current music volume setting
    private static double currentSoundVolume = 0.7;        // Current sound effects volume setting
    private static boolean musicEnabled = true;            // Music playback enabled flag
    private static boolean soundEffectsEnabled = true;     // Sound effects enabled flag

    /** Path to background music WAV file */
    public static final String SOUND_BACKGROUND = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\backgroundsound.wav";

    /** Path to line deletion sound WAV file */
    public static final String SOUND_DELETE_LINE = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\delete line.wav";

    /** Path to game over sound WAV file */
    public static final String SOUND_GAME_OVER = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\gameover.wav";

    /** Path to level up sound WAV file */
    public static final String SOUND_LEVEL_UP = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\levelup.wav";

    /** Path to quick jump/movement sound WAV file */
    public static final String SOUND_QUICK_JUMP = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\quick-jump.wav";

    /** Path to rotation sound WAV file */
    public static final String SOUND_ROTATION = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\rotation.wav";

    /** Path to touch floor/landing sound WAV file */
    public static final String SOUND_TOUCH_FLOOR = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\touch floor.wav";

    /** Alias for power-up sound (uses level up sound) */
    public static final String SOUND_POWER_UP = SOUND_LEVEL_UP;

    /** Alias for victory sound (uses level up sound) */
    public static final String SOUND_VICTORY = SOUND_LEVEL_UP;

    /** Path to boss level sound effect MP3 file */
    public static final String SOUND_BOSS_LEVEL = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\bosslevel_levelup.mp3";

    /** Path to boss level background music MP3 file */
    public static final String SOUND_BOSS_MUSIC = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\boss_level_background.mp3";

    // Audio clip storage and state management
    private static Map<String, Clip> wavClips = new HashMap<>();    // Stores loaded WAV audio clips
    private static Map<String, Clip> mp3Clips = new HashMap<>();    // Stores registered MP3 audio clips
    private static boolean backgroundMusicPlaying = false;          // Background music playback status
    private static boolean stopBackgroundMusic = false;             // Flag to stop background music
    private static Clip backgroundMusicClip;                        // Reference to current background music clip
    private static Clip bossMusicClip;                              // Reference to boss level music clip
    private static boolean bossModeActive = false;                  // Boss level music mode flag
    private static boolean initialized = false;                     // Sound system initialization flag

    /**
     * Initializes the sound system by loading all audio files.
     * Creates AudioInputStreams for WAV files and registers MP3 files.
     * Must be called before any sound playback operations.
     * Prints initialization status to console for debugging.
     */
    public static void initializeSoundSystem() {
        if (initialized) return;

        try {
            System.out.println("Initializing sound system...");

            // Load all WAV sound effects and music
            initializeWavClip(SOUND_BACKGROUND, "Background Music");
            initializeWavClip(SOUND_ROTATION, "Rotation");
            initializeWavClip(SOUND_QUICK_JUMP, "Quick Jump");
            initializeWavClip(SOUND_TOUCH_FLOOR, "Touch Floor");
            initializeWavClip(SOUND_DELETE_LINE, "Delete Line");
            initializeWavClip(SOUND_GAME_OVER, "Game Over");
            initializeWavClip(SOUND_LEVEL_UP, "Level Up");

            // Load boss-specific audio files
            initializeBossLevelSounds();

            // Store reference to background music clip
            backgroundMusicClip = wavClips.get(SOUND_BACKGROUND);

            initialized = true;
            System.out.println("✓ Sound system initialized successfully");
            System.out.println("✓ WAV files loaded: " + wavClips.size());
            System.out.println("✓ MP3 files loaded: " + mp3Clips.size());
            System.out.println("✓ All sounds initialized successfully");

        } catch (Exception e) {
            System.err.println("Error initializing sound system: " + e.getMessage());
        }
    }

    /**
     * Loads boss-level specific audio files.
     * Attempts to load MP3 files for boss level sounds and music.
     * Falls back to standard sounds if MP3 files are not found or unsupported.
     */
    private static void initializeBossLevelSounds() {
        try {
            File bossSoundFile = new File(SOUND_BOSS_LEVEL);
            if (bossSoundFile.exists() && SOUND_BOSS_LEVEL.toLowerCase().endsWith(".mp3")) {
                initializeMp3Clip(SOUND_BOSS_LEVEL, "Boss Level");
                System.out.println("✓ Boss level sound (MP3) loaded: " + getFileName(SOUND_BOSS_LEVEL));
            } else {
                System.out.println("⚠ Boss level sound not found or not MP3, will use level up sound as fallback");
                System.out.println("  Path: " + SOUND_BOSS_LEVEL);
                System.out.println("  Exists: " + bossSoundFile.exists());
            }
        } catch (Exception e) {
            System.err.println("⚠ Error loading boss level sound: " + e.getMessage());
        }

        try {
            File bossMusicFile = new File(SOUND_BOSS_MUSIC);
            if (bossMusicFile.exists() && SOUND_BOSS_MUSIC.toLowerCase().endsWith(".mp3")) {
                initializeMp3Clip(SOUND_BOSS_MUSIC, "Boss Music");
                bossMusicClip = mp3Clips.get(SOUND_BOSS_MUSIC);
                System.out.println("✓ Boss music (MP3) loaded: " + getFileName(SOUND_BOSS_MUSIC));
            } else {
                System.out.println("⚠ Boss music not found or not MP3, will use normal music");
                System.out.println("  Path: " + SOUND_BOSS_MUSIC);
                System.out.println("  Exists: " + bossMusicFile.exists());
            }
        } catch (Exception e) {
            System.err.println("⚠ Error loading boss music: " + e.getMessage());
        }
    }

    /**
     * Loads a WAV audio file and creates a reusable Clip object.
     *
     * @param filePath The full path to the WAV file
     * @param soundName Descriptive name for debugging/logging
     */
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
     * Registers an MP3 audio file in the system.
     * Note: Java's built-in AudioSystem has limited MP3 support.
     *
     * @param filePath The full path to the MP3 file
     * @param soundName Descriptive name for debugging/logging
     */
    private static void initializeMp3Clip(String filePath, String soundName) {
        try {
            File soundFile = new File(filePath);
            if (soundFile.exists() && filePath.toLowerCase().endsWith(".mp3")) {
                Clip placeholderClip = AudioSystem.getClip();
                mp3Clips.put(filePath, placeholderClip);
                System.out.println("✓ " + soundName + " MP3 registered: " + getFileName(filePath));
                System.out.println("  ⚠ Note: MP3 playback requires additional libraries");
            } else {
                System.err.println("✗ MP3 file not found: " + filePath);
            }
        } catch (Exception e) {
            System.err.println("Error registering MP3 sound " + soundName + ": " + e.getMessage());
        }
    }

    /**
     * Attempts to play an MP3 sound file.
     * Falls back to WAV sounds due to Java's limited MP3 support.
     *
     * @param fileName Path to the MP3 file to play
     */
    private static void playMp3Sound(String fileName) {
        if (!soundsEnabled || soundVolume <= 0) return;

        System.out.println("⚠ Attempting to play MP3: " + getFileName(fileName));
        System.out.println("  Note: Java's built-in AudioSystem doesn't support MP3 directly");
        System.out.println("  Using WAV fallback sound instead");

        if (fileName.equals(SOUND_BOSS_LEVEL)) {
            playLevelUpSound();
        } else if (fileName.equals(SOUND_BOSS_MUSIC)) {
            System.out.println("⚠ Boss music MP3 cannot be played, using normal music");
        }
    }

    /**
     * Plays a sound effect from the specified file.
     * Respects volume settings and sound effect toggle.
     *
     * @param fileName Path to the audio file to play
     */
    public static void playSound(String fileName) {
        if (!soundsEnabled || !soundEffectsEnabled) {
            return;
        }

        try {
            if (soundVolume > 0) {
                if (fileName.toLowerCase().endsWith(".mp3")) {
                    playMp3Sound(fileName);
                    return;
                }

                Clip clip = wavClips.get(fileName);
                if (clip != null) {
                    if (fileName.equals(SOUND_BACKGROUND)) {
                        return;
                    }

                    clip.stop();
                    clip.setFramePosition(0);

                    FloatControl gainControl = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                    float dB = (float) (Math.log(soundVolume) / Math.log(10.0) * 20.0);
                    gainControl.setValue(dB);

                    clip.start();
                    System.out.println("🔊 Playing WAV: " + getFileName(fileName) + " (Volume: " + (int)(soundVolume * 100) + "%)");
                } else {
                    System.err.println("✗ Sound not found: " + getFileName(fileName));
                }
            }
        } catch (Exception e) {
            System.err.println("Error playing sound " + getFileName(fileName) + ": " + e.getMessage());
        }
    }

    /**
     * Starts playing background music with specified volume.
     * Stops any currently playing music first.
     *
     * @param fileName Path to the background music file
     * @param volume Volume level (0.0 to 1.0)
     */
    public static void playBackgroundMusic(String fileName, double volume) {
        if (!soundsEnabled || !musicEnabled || musicVolume <= 0) return;

        try {
            boolean isBossMusic = fileName.equals(SOUND_BOSS_MUSIC);

            stopBackgroundMusic();

            if (isBossMusic && fileName.toLowerCase().endsWith(".mp3")) {
                System.out.println("⚠ Cannot play MP3 boss music, using normal music instead");
                playNormalBackgroundMusic();
                return;
            }

            Clip clip = wavClips.get(fileName);
            if (clip != null) {
                FloatControl gainControl = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                float dB = (float) (Math.log(volume) / Math.log(10.0) * 20.0);
                gainControl.setValue(dB);

                clip.loop(Clip.LOOP_CONTINUOUSLY);
                clip.start();
                backgroundMusicPlaying = true;
                bossModeActive = isBossMusic;

                String musicType = isBossMusic ? "BOSS" : "Normal";
                System.out.println("🎵 " + musicType + " music STARTED: " + getFileName(fileName) + " (Volume: " + (int)(volume * 100) + "%)");
            }
        } catch (Exception e) {
            System.err.println("Error playing background music: " + e.getMessage());
        }
    }

    /**
     * Plays the normal background music as fallback for unsupported formats.
     */
    private static void playNormalBackgroundMusic() {
        Clip clip = wavClips.get(SOUND_BACKGROUND);
        if (clip != null) {
            FloatControl gainControl = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            float dB = (float) (Math.log(musicVolume) / Math.log(10.0) * 20.0);
            gainControl.setValue(dB);

            clip.loop(Clip.LOOP_CONTINUOUSLY);
            clip.start();
            backgroundMusicPlaying = true;
            bossModeActive = false;
            System.out.println("🎵 Normal music STARTED (boss music fallback)");
        }
    }

    /**
     * Plays the boss level sound effect with enhanced volume.
     * Falls back to enhanced level up sound if boss sound is unavailable.
     */
    public static void playBossLevelSound() {
        if (!soundsEnabled || currentSoundVolume == 0) return;

        try {
            if (mp3Clips.containsKey(SOUND_BOSS_LEVEL)) {
                System.out.println("🔊 Attempting to play boss level MP3 sound");
                playMp3Sound(SOUND_BOSS_LEVEL);
            } else {
                double originalVolume = soundVolume;
                soundVolume = Math.min(1.0, soundVolume * 1.3);
                System.out.println("🔊 Playing enhanced level up sound (boss level fallback)");
                playLevelUpSound();
                soundVolume = originalVolume;
            }
        } catch (Exception e) {
            System.err.println("❌ Error playing boss level sound: " + e.getMessage());
            try {
                playLevelUpSound();
            } catch (Exception ex) {
            }
        }
    }

    /**
     * Plays a victory sound sequence with multiple sound effects.
     * Creates a celebratory audio sequence in a separate thread.
     */
    public static void playVictorySound() {
        if (!soundsEnabled || currentSoundVolume == 0) return;

        try {
            System.out.println("🎉 PLAYING VICTORY SOUND!");

            double originalSoundVolume = soundVolume;
            double originalMusicVolume = musicVolume;

            soundVolume = Math.min(1.0, soundVolume * 1.5);

            new Thread(() -> {
                try {
                    playLevelUpSound();
                    Thread.sleep(300);

                    double tempVolume = soundVolume;
                    soundVolume = tempVolume * 0.7;
                    playGameOverSound();
                    soundVolume = tempVolume;
                    Thread.sleep(400);

                    playLevelUpSound();
                    Thread.sleep(200);

                    playMoveSound();
                    Thread.sleep(150);

                    playLevelUpSound();

                    soundVolume = originalSoundVolume;
                    musicVolume = originalMusicVolume;

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    soundVolume = originalSoundVolume;
                    musicVolume = originalMusicVolume;
                }
            }).start();

        } catch (Exception e) {
            System.err.println("❌ Error playing victory sound: " + e.getMessage());
            playLevelUpSound();
        }
    }

    /**
     * Starts boss level background music.
     * Enhances normal music volume if boss music is unavailable.
     */
    public static void startBossMusic() {
        if (!soundsEnabled || !musicEnabled || currentMusicVolume == 0) return;

        try {
            if (mp3Clips.containsKey(SOUND_BOSS_MUSIC)) {
                System.out.println("🎵 Attempting to start boss music (MP3)");
                double originalVolume = musicVolume;
                musicVolume = Math.min(1.0, musicVolume * 1.2);
                playNormalBackgroundMusic();
                musicVolume = originalVolume;
                bossModeActive = true;
                System.out.println("🎵 Using enhanced normal music (boss music fallback)");
            } else {
                System.out.println("⚠ No boss music found, using enhanced normal music");
                double originalVolume = musicVolume;
                musicVolume = Math.min(1.0, musicVolume * 1.2);
                startGameMusic();
                musicVolume = originalVolume;
                bossModeActive = true;
            }
        } catch (Exception e) {
            System.err.println("❌ Error starting boss music: " + e.getMessage());
            startGameMusic();
        }
    }

    /**
     * Stops boss music and returns to normal background music.
     */
    public static void stopBossMusic() {
        if (!bossModeActive) return;

        bossModeActive = false;

        stopBackgroundMusic();
        startGameMusic();
        System.out.println("🎵 Returned to normal music");
    }

    /**
     * Plays an enhanced level up sound with double playback.
     * Increases volume and plays the sound twice with a delay.
     */
    public static void playEnhancedLevelUpSound() {
        if (!soundsEnabled || !soundEffectsEnabled || currentSoundVolume == 0) return;

        playLevelUpSound();

        try {
            double originalVolume = soundVolume;
            soundVolume = Math.min(1.0, soundVolume * 1.5);

            Clip clip = wavClips.get(SOUND_LEVEL_UP);
            if (clip != null) {
                new Thread(() -> {
                    try {
                        Thread.sleep(500);
                        playLevelUpSound();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }).start();
            }

            soundVolume = originalVolume;
        } catch (Exception e) {
            System.err.println("❌ Error playing enhanced level up sound: " + e.getMessage());
        }
    }

    /**
     * Plays enhanced game over sound with music fade-out effect.
     * Gradually fades out background music while playing game over sound.
     */
    public static void playEnhancedGameOverSound() {
        if (!soundsEnabled || !soundEffectsEnabled || currentSoundVolume == 0) return;

        playGameOverSound();

        try {
            if (backgroundMusicPlaying) {
                new Thread(() -> {
                    try {
                        for (int i = 100; i >= 0; i -= 10) {
                            double fadeVolume = (musicVolume * i) / 100.0;
                            setMusicVolume(fadeVolume);
                            Thread.sleep(200);
                        }

                        stopBackgroundMusic();
                        setMusicVolume(currentMusicVolume);

                    } catch (Exception e) {
                        stopBackgroundMusic();
                    }
                }).start();
            }
        } catch (Exception e) {
            System.err.println("❌ Error playing enhanced game over sound: " + e.getMessage());
            playGameOverSound();
        }
    }

    /**
     * Plays a complete victory sequence with music fade and victory sounds.
     * Fades out music, plays victory sounds, then restarts music.
     */
    public static void playVictorySequence() {
        if (!soundsEnabled) return;

        new Thread(() -> {
            try {
                if (backgroundMusicPlaying) {
                    for (int i = 100; i >= 0; i -= 20) {
                        double fadeVolume = (musicVolume * i) / 100.0;
                        setMusicVolume(fadeVolume);
                        Thread.sleep(100);
                    }
                    stopBackgroundMusic();
                    setMusicVolume(currentMusicVolume);
                }

                Thread.sleep(200);
                playVictorySound();
                Thread.sleep(2000);

                if (soundsEnabled && musicEnabled && currentMusicVolume > 0) {
                    double originalMusicVolume = musicVolume;
                    musicVolume = Math.min(1.0, musicVolume * 1.3);
                    startGameMusic();
                    musicVolume = originalMusicVolume;
                }

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                System.err.println("❌ Error in victory sequence: " + e.getMessage());
            }
        }).start();
    }

    /**
     * Stops all background music playback.
     * Resets playback position and clears music state flags.
     */
    public static void stopBackgroundMusic() {
        try {
            if (backgroundMusicClip != null) {
                backgroundMusicClip.stop();
                backgroundMusicClip.setFramePosition(0);
            }

            backgroundMusicPlaying = false;
            bossModeActive = false;
            System.out.println("🎵 Background music stopped");
        } catch (Exception e) {
            System.err.println("Error stopping background music: " + e.getMessage());
        }
    }

    /**
     * Pauses background music without resetting playback position.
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
     * Resumes paused background music from current position.
     */
    public static void resumeBackgroundMusic() {
        if (!soundsEnabled || !musicEnabled || musicVolume <= 0) return;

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
     * Sets the background music volume.
     * Updates volume for currently playing music and persists setting.
     *
     * @param volume New volume level (0.0 to 1.0)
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

        if (musicVolume <= 0 && backgroundMusicPlaying) {
            stopBackgroundMusic();
        } else if (musicVolume > 0 && soundsEnabled && musicEnabled && !backgroundMusicPlaying) {
            startGameMusic();
        }
    }

    /**
     * Sets the sound effects volume.
     *
     * @param volume New volume level (0.0 to 1.0)
     */
    public static void setSoundVolume(double volume) {
        soundVolume = Math.max(0.0, Math.min(1.0, volume));
        currentSoundVolume = soundVolume;
        System.out.println("🔊 Sound volume: " + (int)(soundVolume * 100) + "%");
    }

    /**
     * Enables or disables all sounds in the game.
     * Stops background music when disabling.
     *
     * @param enabled True to enable sounds, false to disable
     */
    public static void setSoundsEnabled(boolean enabled) {
        soundsEnabled = enabled;
        if (!enabled) {
            stopBackgroundMusic();
            System.out.println("🔇 Sounds disabled");
        } else {
            currentMusicVolume = musicVolume;
            currentSoundVolume = soundVolume;
            if (musicVolume > 0 && musicEnabled) {
                startGameMusic();
            }
            System.out.println("🔊 Sounds enabled");
        }
    }

    /**
     * Toggles background music on/off.
     * Starts or stops music based on current state.
     */
    public static void toggleMusic() {
        musicEnabled = !musicEnabled;
        if (musicEnabled && soundsEnabled && musicVolume > 0) {
            startGameMusic();
            System.out.println("🎵 Music enabled");
        } else {
            stopBackgroundMusic();
            System.out.println("🎵 Music disabled");
        }
    }

    /**
     * Toggles sound effects on/off.
     * Does not affect background music.
     */
    public static void toggleSoundEffects() {
        soundEffectsEnabled = !soundEffectsEnabled;
        System.out.println("🔊 Sound effects " + (soundEffectsEnabled ? "enabled" : "disabled"));
    }

    /**
     * Toggles mute state for all sounds.
     *
     * @return New sounds enabled state
     */
    public static boolean toggleMute() {
        setSoundsEnabled(!soundsEnabled);
        return soundsEnabled;
    }

    /**
     * Gets the master sounds enabled state.
     *
     * @return True if sounds are enabled
     */
    public static boolean isSoundsEnabled() {
        return soundsEnabled;
    }

    /**
     * Checks if music is currently enabled and playing.
     *
     * @return True if music is enabled and sounds are on
     */
    public static boolean isMusicEnabled() {
        return soundsEnabled && musicEnabled;
    }

    /**
     * Checks if sound effects are currently enabled.
     *
     * @return True if sound effects are enabled and sounds are on
     */
    public static boolean isSoundEffectsEnabled() {
        return soundsEnabled && soundEffectsEnabled;
    }

    /**
     * Gets the current effective music volume.
     *
     * @return Current music volume (0.0 if disabled)
     */
    public static double getCurrentMusicVolume() {
        return soundsEnabled && musicEnabled ? currentMusicVolume : 0.0;
    }

    /**
     * Gets the current effective sound effects volume.
     *
     * @return Current sound volume (0.0 if disabled)
     */
    public static double getCurrentSoundVolume() {
        return soundsEnabled && soundEffectsEnabled ? currentSoundVolume : 0.0;
    }

    /**
     * Gets the stored music volume setting.
     *
     * @return Music volume setting regardless of enabled state
     */
    public static double getMusicVolumeSetting() {
        return currentMusicVolume;
    }

    /**
     * Gets the stored sound effects volume setting.
     *
     * @return Sound volume setting regardless of enabled state
     */
    public static double getSoundVolumeSetting() {
        return currentSoundVolume;
    }

    /**
     * Checks if boss mode music is currently active.
     *
     * @return True if boss music is playing
     */
    public static boolean isBossModeActive() {
        return bossModeActive;
    }

    /**
     * Resets all volume settings to default values.
     * Default: Music 50%, Sound 70%
     */
    public static void resetToDefaultVolumes() {
        currentMusicVolume = 0.5;
        currentSoundVolume = 0.7;
        musicVolume = 0.5;
        soundVolume = 0.7;
        System.out.println("🔄 Volumes reset to defaults");
    }

    /**
     * Increases music volume by specified amount.
     *
     * @param amount Amount to increase volume (0.0 to 1.0)
     */
    public static void increaseMusicVolume(double amount) {
        double newVolume = Math.min(1.0, currentMusicVolume + amount);
        setMusicVolume(newVolume);
    }

    /**
     * Decreases music volume by specified amount.
     *
     * @param amount Amount to decrease volume (0.0 to 1.0)
     */
    public static void decreaseMusicVolume(double amount) {
        double newVolume = Math.max(0.0, currentMusicVolume - amount);
        setMusicVolume(newVolume);
    }

    /**
     * Increases sound effects volume by specified amount.
     *
     * @param amount Amount to increase volume (0.0 to 1.0)
     */
    public static void increaseSoundVolume(double amount) {
        double newVolume = Math.min(1.0, currentSoundVolume + amount);
        setSoundVolume(newVolume);
    }

    /**
     * Decreases sound effects volume by specified amount.
     *
     * @param amount Amount to decrease volume (0.0 to 1.0)
     */
    public static void decreaseSoundVolume(double amount) {
        double newVolume = Math.max(0.0, currentSoundVolume - amount);
        setSoundVolume(newVolume);
    }

    /**
     * Convenience method to play rotation sound effect.
     */
    public static void playRotationSound() {
        playSound(SOUND_ROTATION);
    }

    /**
     * Convenience method to play piece movement sound effect.
     */
    public static void playMoveSound() {
        playSound(SOUND_QUICK_JUMP);
    }

    /**
     * Convenience method to play piece landing sound effect.
     */
    public static void playLandingSound() {
        playSound(SOUND_TOUCH_FLOOR);
    }

    /**
     * Convenience method to play line clear sound effect.
     */
    public static void playLineClearSound() {
        playSound(SOUND_DELETE_LINE);
    }

    /**
     * Convenience method to play level up sound effect.
     */
    public static void playLevelUpSound() {
        playSound(SOUND_LEVEL_UP);
    }

    /**
     * Convenience method to play game over sound effect.
     */
    public static void playGameOverSound() {
        playSound(SOUND_GAME_OVER);
    }

    /**
     * Convenience method to play power-up sound effect.
     */
    public static void playPowerUpSound() {
        playSound(SOUND_POWER_UP);
    }

    /**
     * Starts the default game background music.
     */
    public static void startGameMusic() {
        if (soundsEnabled && musicEnabled && musicVolume > 0) {
            playBackgroundMusic(SOUND_BACKGROUND, musicVolume);
        }
    }

    /**
     * Prints current sound settings to console for debugging.
     */
    public static void printSoundSettings() {
        System.out.println("=== Sound Settings ===");
        System.out.println("Sounds Enabled: " + soundsEnabled);
        System.out.println("Music Enabled: " + musicEnabled);
        System.out.println("Sound Effects Enabled: " + soundEffectsEnabled);
        System.out.println("Music Volume: " + String.format("%.0f%%", currentMusicVolume * 100));
        System.out.println("Sound Volume: " + String.format("%.0f%%", currentSoundVolume * 100));
        System.out.println("Background Music Playing: " + backgroundMusicPlaying);
        System.out.println("Boss Mode Active: " + bossModeActive);
        System.out.println("WAV Sounds Loaded: " + wavClips.size());
        System.out.println("MP3 Sounds Registered: " + mp3Clips.size());
        System.out.println("======================");
    }

    /**
     * Checks if background music is currently playing.
     *
     * @return True if background music is playing
     */
    public static boolean isBackgroundMusicPlaying() {
        return backgroundMusicPlaying;
    }

    /**
     * Gets a descriptive status of current background music.
     *
     * @return String describing music state
     */
    public static String getBackgroundMusicStatus() {
        if (!backgroundMusicPlaying) return "Stopped";
        return bossModeActive ? "Boss Music (Enhanced)" : "Normal Music";
    }

    /**
     * Extracts filename from full path for cleaner logging.
     *
     * @param fullPath Complete file path
     * @return Just the filename portion
     */
    private static String getFileName(String fullPath) {
        return fullPath.substring(fullPath.lastIndexOf("\\") + 1);
    }

    /**
     * Cleans up all audio resources and resets sound system.
     * Stops all playback and closes audio clips.
     * Should be called when game exits.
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

            for (Clip clip : mp3Clips.values()) {
                if (clip != null) {
                    clip.close();
                }
            }
            mp3Clips.clear();

            initialized = false;
            System.out.println("🧹 Sound manager cleaned up");
        } catch (Exception e) {
            System.err.println("Error during cleanup: " + e.getMessage());
        }
    }
}