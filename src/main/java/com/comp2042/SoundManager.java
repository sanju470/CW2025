package com.comp2042;

import javax.sound.sampled.*;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * SoundManager: Manages all audio playback for the Tetris game including
 * background music, sound effects, volume control, and audio state management.
 *
 * <p>This class provides a centralized audio system for playing game sounds,
 * managing volume levels, and handling different audio formats (WAV and MP3).
 * It includes support for normal gameplay sounds, boss mode audio, and
 * special effects like victory sequences.</p>
 *
 * <p>Key features include:</p>
 * <ul>
 *   <li>Volume control for music and sound effects separately</li>
 *   <li>Boss mode audio with enhanced effects</li>
 *   <li>Victory and power-up sound sequences</li>
 *   <li>Audio format compatibility (WAV natively, MP3 with fallback)</li>
 *   <li>Sound state persistence and management</li>
 * </ul>
 *
 * @author COMP2042 Team
 * @version 1.0
 */
public class SoundManager {

    /** Global flag indicating whether sounds are enabled */
    private static boolean soundsEnabled = true;

    /** Volume level for sound effects (0.0 to 1.0) */
    private static double soundVolume = 0.7;

    /** Volume level for background music (0.0 to 1.0) */
    private static double musicVolume = 0.5;

    /** Current music volume for display purposes */
    private static double currentMusicVolume = 0.5;

    /** Current sound effects volume for display purposes */
    private static double currentSoundVolume = 0.7;

    /** Flag indicating whether music playback is enabled */
    private static boolean musicEnabled = true;

    /** Flag indicating whether sound effects playback is enabled */
    private static boolean soundEffectsEnabled = true;

    /** Path to background music WAV file */
    public static final String SOUND_BACKGROUND = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\backgroundsound.wav";

    /** Path to line deletion sound effect WAV file */
    public static final String SOUND_DELETE_LINE = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\delete line.wav";

    /** Path to game over sound effect WAV file */
    public static final String SOUND_GAME_OVER = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\gameover.wav";

    /** Path to level up sound effect WAV file */
    public static final String SOUND_LEVEL_UP = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\levelup.wav";

    /** Path to quick jump/movement sound effect WAV file */
    public static final String SOUND_QUICK_JUMP = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\quick-jump.wav";

    /** Path to piece rotation sound effect WAV file */
    public static final String SOUND_ROTATION = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\rotation.wav";

    /** Path to piece landing sound effect WAV file */
    public static final String SOUND_TOUCH_FLOOR = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\touch floor.wav";

    /** Path to power-up sound effect (reuses level up sound) */
    public static final String SOUND_POWER_UP = SOUND_LEVEL_UP;

    /** Path to victory sound effect (reuses level up sound with enhanced effect) */
    public static final String SOUND_VICTORY = SOUND_LEVEL_UP;

    /** Path to boss level activation sound MP3 file */
    public static final String SOUND_BOSS_LEVEL = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\bosslevel_levelup.mp3";

    /** Path to boss level background music MP3 file */
    public static final String SOUND_BOSS_MUSIC = "C:\\Users\\sanjivan\\Desktop\\sanju\\uni\\game\\CW2025\\CW2025-master\\target\\CW2025\\src\\main\\resources\\audio\\boss_level_background.mp3";

    /** Map storing loaded WAV audio clips */
    private static Map<String, Clip> wavClips = new HashMap<>();

    /** Map storing registered MP3 audio clips (with fallback handling) */
    private static Map<String, Clip> mp3Clips = new HashMap<>();

    /** Flag indicating whether background music is currently playing */
    private static boolean backgroundMusicPlaying = false;

    /** Flag indicating whether background music should be stopped */
    private static boolean stopBackgroundMusic = false;

    /** Reference to the current background music clip (WAV format) */
    private static Clip backgroundMusicClip;

    /** Reference to the boss music clip (MP3 format with fallback) */
    private static Clip bossMusicClip;

    /** Flag indicating whether boss mode audio is currently active */
    private static boolean bossModeActive = false;

    /** Flag indicating whether the sound system has been initialized */
    private static boolean initialized = false;

    /**
     * Initializes the sound system if not already initialized.
     * Loads all audio files and prepares them for playback.
     *
     * <p>This method should be called once at application startup before
     * any audio playback attempts.</p>
     */
    public static void initializeSoundSystem() {
        if (initialized) return;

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

            // NEW: Try to initialize boss level sounds (MP3 format)
            initializeBossLevelSounds();

            // Store background music clip reference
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
     * Initializes boss level sounds with fallback handling.
     * Attempts to load MP3 files and provides fallbacks if unavailable.
     */
    private static void initializeBossLevelSounds() {
        // Try to load boss level sound (MP3)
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

        // Try to load boss music (MP3)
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
     * Initializes a WAV audio clip from the specified file path.
     *
     * @param filePath the full path to the WAV audio file
     * @param soundName a descriptive name for the sound (for logging)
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
     * Initializes an MP3 audio clip with fallback handling.
     * Since Java's built-in AudioSystem doesn't natively support MP3,
     * this method registers the file and provides fallback options.
     *
     * @param filePath the full path to the MP3 audio file
     * @param soundName a descriptive name for the sound (for logging)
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
     * Attempts to play an MP3 sound file with WAV fallback.
     *
     * @param fileName the full path to the MP3 file to play
     */
    private static void playMp3Sound(String fileName) {
        if (!soundsEnabled || soundVolume <= 0) return;

        System.out.println("⚠ Attempting to play MP3: " + getFileName(fileName));
        System.out.println("  Note: Java's built-in AudioSystem doesn't support MP3 directly");
        System.out.println("  Using WAV fallback sound instead");

        // Fallback to level up sound for boss level, normal sounds for others
        if (fileName.equals(SOUND_BOSS_LEVEL)) {
            playLevelUpSound();
        } else if (fileName.equals(SOUND_BOSS_MUSIC)) {
            System.out.println("⚠ Boss music MP3 cannot be played, using normal music");
        }
    }

    /**
     * Plays a sound effect once at the current sound effect volume.
     *
     * @param fileName the full path to the sound file to play
     */
    public static void playSound(String fileName) {
        if (!soundsEnabled || !soundEffectsEnabled) {
            return;
        }

        try {
            if (soundVolume > 0) {
                // Check if it's an MP3 file
                if (fileName.toLowerCase().endsWith(".mp3")) {
                    playMp3Sound(fileName);
                    return;
                }

                // Handle WAV files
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
                } else {
                    System.err.println("✗ Sound not found: " + getFileName(fileName));
                }
            }
        } catch (Exception e) {
            System.err.println("Error playing sound " + getFileName(fileName) + ": " + e.getMessage());
        }
    }

    /**
     * Plays background music on continuous loop.
     *
     * @param fileName the full path to the background music file
     * @param volume the volume level to play at (0.0 to 1.0)
     */
    public static void playBackgroundMusic(String fileName, double volume) {
        if (!soundsEnabled || !musicEnabled || musicVolume <= 0) return;

        try {
            // Check if this is a boss music file
            boolean isBossMusic = fileName.equals(SOUND_BOSS_MUSIC);

            // Stop any existing background music
            stopBackgroundMusic();

            if (isBossMusic && fileName.toLowerCase().endsWith(".mp3")) {
                System.out.println("⚠ Cannot play MP3 boss music, using normal music instead");
                // Fallback to normal music
                playNormalBackgroundMusic();
                return;
            }

            Clip clip = wavClips.get(fileName);
            if (clip != null) {
                // Set volume control for background music
                FloatControl gainControl = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                float dB = (float) (Math.log(volume) / Math.log(10.0) * 20.0);
                gainControl.setValue(dB);

                clip.loop(Clip.LOOP_CONTINUOUSLY);
                clip.start();
                backgroundMusicPlaying = true;

                // Update boss mode tracking
                bossModeActive = isBossMusic;

                String musicType = isBossMusic ? "BOSS" : "Normal";
                System.out.println("🎵 " + musicType + " music STARTED: " + getFileName(fileName) + " (Volume: " + (int)(volume * 100) + "%)");
            }
        } catch (Exception e) {
            System.err.println("Error playing background music: " + e.getMessage());
        }
    }

    /**
     * Plays normal background music as a fallback when boss music is unavailable.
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
     * Plays the boss level activation sound with enhanced effects.
     * Uses level up sound as fallback if boss sound is unavailable.
     */
    public static void playBossLevelSound() {
        if (!soundsEnabled || currentSoundVolume == 0) return;

        try {
            // Check if we have a boss level sound file
            if (mp3Clips.containsKey(SOUND_BOSS_LEVEL)) {
                System.out.println("🔊 Attempting to play boss level MP3 sound");
                // Try to play MP3 (will fallback to WAV)
                playMp3Sound(SOUND_BOSS_LEVEL);
            } else {
                // Fallback: Use level up sound with higher volume for more impact
                double originalVolume = soundVolume;
                soundVolume = Math.min(1.0, soundVolume * 1.3); // Increase volume by 30%
                System.out.println("🔊 Playing enhanced level up sound (boss level fallback)");
                playLevelUpSound();
                soundVolume = originalVolume;
            }
        } catch (Exception e) {
            System.err.println("❌ Error playing boss level sound: " + e.getMessage());
            // Silent fallback - don't crash the game
            try {
                playLevelUpSound(); // Last resort fallback
            } catch (Exception ex) {
                // Completely silent fallback
            }
        }
    }

    /**
     * Plays a victory sound sequence consisting of multiple sound effects
     * played in sequence for a celebratory effect.
     */
    public static void playVictorySound() {
        if (!soundsEnabled || currentSoundVolume == 0) return;

        try {
            System.out.println("🎉 PLAYING VICTORY SOUND!");

            // Save original volumes
            double originalSoundVolume = soundVolume;
            double originalMusicVolume = musicVolume;

            // Temporarily increase sound volume for victory
            soundVolume = Math.min(1.0, soundVolume * 1.5);

            // Play a sequence of sounds for victory celebration
            new Thread(() -> {
                try {
                    // 1. Play level up sound (first time)
                    playLevelUpSound();
                    Thread.sleep(300);

                    // 2. Play game over sound with lower volume (reused as fanfare)
                    double tempVolume = soundVolume;
                    soundVolume = tempVolume * 0.7;
                    playGameOverSound();
                    soundVolume = tempVolume;
                    Thread.sleep(400);

                    // 3. Play level up sound again (echo effect)
                    playLevelUpSound();
                    Thread.sleep(200);

                    // 4. Play quick jump sound (celebratory)
                    playMoveSound();
                    Thread.sleep(150);

                    // 5. Final level up sound
                    playLevelUpSound();

                    // Restore original volume
                    soundVolume = originalSoundVolume;
                    musicVolume = originalMusicVolume;

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    // Restore volumes if interrupted
                    soundVolume = originalSoundVolume;
                    musicVolume = originalMusicVolume;
                }
            }).start();

        } catch (Exception e) {
            System.err.println("❌ Error playing victory sound: " + e.getMessage());
            // Fallback to simple level up sound
            playLevelUpSound();
        }
    }

    /**
     * Switches to boss level music with enhanced intensity.
     * Falls back to normal music with increased volume if boss music is unavailable.
     */
    public static void startBossMusic() {
        if (!soundsEnabled || !musicEnabled || currentMusicVolume == 0) return;

        try {
            // Check if we have boss music
            if (mp3Clips.containsKey(SOUND_BOSS_MUSIC)) {
                System.out.println("🎵 Attempting to start boss music (MP3)");
                // Note: We can't actually play MP3 with Java's built-in AudioSystem
                // Fallback to normal music with increased volume
                double originalVolume = musicVolume;
                musicVolume = Math.min(1.0, musicVolume * 1.2); // 20% louder for boss mode
                playNormalBackgroundMusic();
                musicVolume = originalVolume;
                bossModeActive = true; // Still mark as boss mode for visual effects
                System.out.println("🎵 Using enhanced normal music (boss music fallback)");
            } else {
                // Fallback: Use normal music but increase tempo/volume
                System.out.println("⚠ No boss music found, using enhanced normal music");
                double originalVolume = musicVolume;
                musicVolume = Math.min(1.0, musicVolume * 1.2);
                startGameMusic();
                musicVolume = originalVolume;
                bossModeActive = true;
            }
        } catch (Exception e) {
            System.err.println("❌ Error starting boss music: " + e.getMessage());
            // Fallback to normal music
            startGameMusic();
        }
    }

    /**
     * Stops boss music and returns to normal game music.
     */
    public static void stopBossMusic() {
        if (!bossModeActive) return;

        bossModeActive = false;

        // Simply restart normal game music
        stopBackgroundMusic();
        startGameMusic();
        System.out.println("🎵 Returned to normal music");
    }

    /**
     * Plays an enhanced level up sound with echo effect.
     */
    public static void playEnhancedLevelUpSound() {
        if (!soundsEnabled || !soundEffectsEnabled || currentSoundVolume == 0) return;

        // Play first level up sound
        playLevelUpSound();

        // Note: For a real echo effect, you'd need to implement a delayed playback
        // Since we're using simple Clip system, we'll just play it louder
        try {
            double originalVolume = soundVolume;
            soundVolume = Math.min(1.0, soundVolume * 1.5); // 50% louder

            // Play again after a short delay (simulated by playing immediately)
            Clip clip = wavClips.get(SOUND_LEVEL_UP);
            if (clip != null) {
                // Try to play again after sound finishes (approx 500ms)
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
     * Plays a dramatic game over sound with music fade-out effect.
     */
    public static void playEnhancedGameOverSound() {
        if (!soundsEnabled || !soundEffectsEnabled || currentSoundVolume == 0) return;

        // Play standard game over sound
        playGameOverSound();

        // Fade out music dramatically
        try {
            if (backgroundMusicPlaying) {
                // Create a simple fade out effect
                new Thread(() -> {
                    try {
                        // Gradually reduce volume over 2 seconds
                        for (int i = 100; i >= 0; i -= 10) {
                            double fadeVolume = (musicVolume * i) / 100.0;
                            setMusicVolume(fadeVolume);
                            Thread.sleep(200);
                        }

                        // Stop the music after fade out
                        stopBackgroundMusic();

                        // Reset volume
                        setMusicVolume(currentMusicVolume);

                    } catch (Exception e) {
                        // Just stop the music if fade fails
                        stopBackgroundMusic();
                    }
                }).start();
            }
        } catch (Exception e) {
            System.err.println("❌ Error playing enhanced game over sound: " + e.getMessage());
            playGameOverSound(); // Fallback to regular sound
        }
    }

    /**
     * Plays a complete victory sequence with music fade and multiple celebratory sounds.
     * This includes fading out current music, playing victory sounds, and starting celebratory music.
     */
    public static void playVictorySequence() {
        if (!soundsEnabled) return;

        new Thread(() -> {
            try {
                // 1. Fade out current music
                if (backgroundMusicPlaying) {
                    for (int i = 100; i >= 0; i -= 20) {
                        double fadeVolume = (musicVolume * i) / 100.0;
                        setMusicVolume(fadeVolume);
                        Thread.sleep(100);
                    }
                    stopBackgroundMusic();
                    setMusicVolume(currentMusicVolume);
                }

                // 2. Wait a moment
                Thread.sleep(200);

                // 3. Play victory sound sequence
                playVictorySound();

                // 4. After victory sounds, play celebratory music (reuse background music at higher volume)
                Thread.sleep(2000); // Wait for victory sounds to finish

                if (soundsEnabled && musicEnabled && currentMusicVolume > 0) {
                    double originalMusicVolume = musicVolume;
                    musicVolume = Math.min(1.0, musicVolume * 1.3); // 30% louder for celebration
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
     * Stops all background music playback and resets playback position.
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
     * Pauses background music playback without resetting playback position.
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
     * Resumes background music playback from where it was paused.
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
     * Sets the volume level for background music.
     *
     * @param volume the new volume level (0.0 to 1.0)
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
        else if (musicVolume > 0 && soundsEnabled && musicEnabled && !backgroundMusicPlaying) {
            startGameMusic();
        }
    }

    /**
     * Sets the volume level for sound effects.
     *
     * @param volume the new volume level (0.0 to 1.0)
     */
    public static void setSoundVolume(double volume) {
        soundVolume = Math.max(0.0, Math.min(1.0, volume));
        currentSoundVolume = soundVolume;
        System.out.println("🔊 Sound volume: " + (int)(soundVolume * 100) + "%");
    }

    /**
     * Enables or disables all sounds.
     *
     * @param enabled true to enable sounds, false to disable all sounds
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
     * Toggles music playback on/off.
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
     * Toggles sound effects playback on/off.
     */
    public static void toggleSoundEffects() {
        soundEffectsEnabled = !soundEffectsEnabled;
        System.out.println("🔊 Sound effects " + (soundEffectsEnabled ? "enabled" : "disabled"));
    }

    /**
     * Toggles mute/unmute for all sounds and returns the new state.
     *
     * @return true if sounds are now enabled, false if muted
     */
    public static boolean toggleMute() {
        setSoundsEnabled(!soundsEnabled);
        return soundsEnabled;
    }

    /**
     * Checks if sounds are currently enabled.
     *
     * @return true if sounds are enabled, false otherwise
     */
    public static boolean isSoundsEnabled() {
        return soundsEnabled;
    }

    /**
     * Checks if music playback is currently enabled.
     *
     * @return true if music is enabled, false otherwise
     */
    public static boolean isMusicEnabled() {
        return soundsEnabled && musicEnabled;
    }

    /**
     * Checks if sound effects playback is currently enabled.
     *
     * @return true if sound effects are enabled, false otherwise
     */
    public static boolean isSoundEffectsEnabled() {
        return soundsEnabled && soundEffectsEnabled;
    }

    /**
     * Gets the current music volume for display purposes.
     * Returns 0.0 if sounds or music are disabled.
     *
     * @return the current music volume (0.0 to 1.0)
     */
    public static double getCurrentMusicVolume() {
        return soundsEnabled && musicEnabled ? currentMusicVolume : 0.0;
    }

    /**
     * Gets the current sound effects volume for display purposes.
     * Returns 0.0 if sounds or sound effects are disabled.
     *
     * @return the current sound effects volume (0.0 to 1.0)
     */
    public static double getCurrentSoundVolume() {
        return soundsEnabled && soundEffectsEnabled ? currentSoundVolume : 0.0;
    }

    /**
     * Gets the actual music volume setting regardless of mute state.
     *
     * @return the stored music volume setting (0.0 to 1.0)
     */
    public static double getMusicVolumeSetting() {
        return currentMusicVolume;
    }

    /**
     * Gets the actual sound effects volume setting regardless of mute state.
     *
     * @return the stored sound effects volume setting (0.0 to 1.0)
     */
    public static double getSoundVolumeSetting() {
        return currentSoundVolume;
    }

    /**
     * Checks if boss mode audio is currently active.
     *
     * @return true if boss mode audio is active, false otherwise
     */
    public static boolean isBossModeActive() {
        return bossModeActive;
    }

    /**
     * Resets all volume levels to their default values.
     */
    public static void resetToDefaultVolumes() {
        currentMusicVolume = 0.5;
        currentSoundVolume = 0.7;
        musicVolume = 0.5;
        soundVolume = 0.7;
        System.out.println("🔄 Volumes reset to defaults");
    }

    /**
     * Increases the music volume by the specified amount.
     *
     * @param amount the amount to increase the volume by
     */
    public static void increaseMusicVolume(double amount) {
        double newVolume = Math.min(1.0, currentMusicVolume + amount);
        setMusicVolume(newVolume);
    }

    /**
     * Decreases the music volume by the specified amount.
     *
     * @param amount the amount to decrease the volume by
     */
    public static void decreaseMusicVolume(double amount) {
        double newVolume = Math.max(0.0, currentMusicVolume - amount);
        setMusicVolume(newVolume);
    }

    /**
     * Increases the sound effects volume by the specified amount.
     *
     * @param amount the amount to increase the volume by
     */
    public static void increaseSoundVolume(double amount) {
        double newVolume = Math.min(1.0, currentSoundVolume + amount);
        setSoundVolume(newVolume);
    }

    /**
     * Decreases the sound effects volume by the specified amount.
     *
     * @param amount the amount to decrease the volume by
     */
    public static void decreaseSoundVolume(double amount) {
        double newVolume = Math.max(0.0, currentSoundVolume - amount);
        setSoundVolume(newVolume);
    }

    // ============================
    // Convenience Methods for Specific Game Events
    // ============================

    /**
     * Plays the piece rotation sound effect.
     */
    public static void playRotationSound() {
        playSound(SOUND_ROTATION);
    }

    /**
     * Plays the piece movement sound effect.
     */
    public static void playMoveSound() {
        playSound(SOUND_QUICK_JUMP);
    }

    /**
     * Plays the piece landing sound effect.
     */
    public static void playLandingSound() {
        playSound(SOUND_TOUCH_FLOOR);
    }

    /**
     * Plays the line clear sound effect.
     */
    public static void playLineClearSound() {
        playSound(SOUND_DELETE_LINE);
    }

    /**
     * Plays the level up sound effect.
     */
    public static void playLevelUpSound() {
        playSound(SOUND_LEVEL_UP);
    }

    /**
     * Plays the game over sound effect.
     */
    public static void playGameOverSound() {
        playSound(SOUND_GAME_OVER);
    }

    /**
     * Plays the power-up sound effect (uses level up sound).
     */
    public static void playPowerUpSound() {
        playSound(SOUND_POWER_UP);
    }

    /**
     * Starts the normal game background music.
     */
    public static void startGameMusic() {
        if (soundsEnabled && musicEnabled && musicVolume > 0) {
            playBackgroundMusic(SOUND_BACKGROUND, musicVolume);
        }
    }

    /**
     * Prints current sound settings for debugging purposes.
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
     * @return true if background music is playing, false otherwise
     */
    public static boolean isBackgroundMusicPlaying() {
        return backgroundMusicPlaying;
    }

    /**
     * Gets a descriptive status of the background music.
     *
     * @return a string describing the background music status
     */
    public static String getBackgroundMusicStatus() {
        if (!backgroundMusicPlaying) return "Stopped";
        return bossModeActive ? "Boss Music (Enhanced)" : "Normal Music";
    }

    /**
     * Extracts the filename from a full file path.
     *
     * @param fullPath the full file path
     * @return just the filename portion of the path
     */
    private static String getFileName(String fullPath) {
        return fullPath.substring(fullPath.lastIndexOf("\\") + 1);
    }

    /**
     * Cleans up all audio resources when the application exits.
     * Stops all playback and closes all audio clips.
     */
    public static void cleanup() {
        try {
            stopBackgroundMusic();

            // Close WAV clips
            for (Clip clip : wavClips.values()) {
                if (clip != null) {
                    clip.stop();
                    clip.close();
                }
            }
            wavClips.clear();

            // Close MP3 placeholder clips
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