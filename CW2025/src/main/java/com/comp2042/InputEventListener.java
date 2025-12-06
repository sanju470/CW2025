package com.comp2042;

import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

/**
 * Interface for handling game input events with support for sliding movement and keyboard shortcuts.
 * Provides default implementations for common input handling patterns including hard drops,
 * rotation, and sliding mechanics with configurable timing.
 */
public interface InputEventListener {

    /** Initial delay before sliding movement starts (milliseconds) */
    int SLIDE_INITIAL_DELAY = 200;

    /** Delay between repeated slide movements (milliseconds) */
    int SLIDE_REPEAT_DELAY = 50;

    /** Timeline animation interval for smooth movement (milliseconds) */
    int SLIDE_TIMELINE_INTERVAL = 16;

    /** Delay for hard drop (instant placement) */
    long HARD_DROP_DELAY = 0;

    /** Interval for soft drop (fast downward movement) */
    long SOFT_DROP_INTERVAL = 50;

    /**
     * Handles downward movement event (manual or automatic).
     *
     * @param event The MoveEvent containing event source information
     * @return DownData with updated game state after movement
     */
    DownData onDownEvent(MoveEvent event);

    /**
     * Handles left movement event.
     *
     * @param event The MoveEvent containing event source information
     * @return ViewData with updated brick position after movement
     */
    ViewData onLeftEvent(MoveEvent event);

    /**
     * Handles right movement event.
     *
     * @param event The MoveEvent containing event source information
     * @return ViewData with updated brick position after movement
     */
    ViewData onRightEvent(MoveEvent event);

    /**
     * Handles rotation event (clockwise or counter-clockwise).
     *
     * @param event The MoveEvent containing rotation direction
     * @return ViewData with updated brick orientation after rotation
     */
    ViewData onRotateEvent(MoveEvent event);

    /**
     * Creates a new game (resets state and starts fresh).
     */
    void createNewGame();

    /**
     * Spawns the next piece (for preview or testing purposes).
     *
     * @return ViewData for the newly spawned brick
     */
    ViewData spawnNextPiece();

    /**
     * Default implementation for handling key pressed events.
     * Maps keyboard inputs to game actions with sound feedback.
     *
     * @param event The JavaFX KeyEvent
     * @param isPaused Whether the game is currently paused
     * @param isGameOver Whether the game is over
     * @param guiController The GUI controller for visual updates
     */
    default void handleKeyPressed(KeyEvent event, boolean isPaused, boolean isGameOver, GuiController guiController) {
        if (event == null) return;
        KeyCode code = event.getCode();

        // Global shortcuts (work even when paused/game over)
        if (code == KeyCode.P) {
            guiController.togglePause();
            event.consume();
            return;
        }
        if (code == KeyCode.N) {
            guiController.newGame();
            event.consume();
            return;
        }

        // Sound control shortcuts
        if (code == KeyCode.M) {
            toggleSoundMute(guiController);
            event.consume();
            return;
        }
        if (code == KeyCode.BRACELEFT || code == KeyCode.MINUS) {
            decreaseVolume(guiController);
            event.consume();
            return;
        }
        if (code == KeyCode.BRACERIGHT || code == KeyCode.EQUALS) {
            increaseVolume(guiController);
            event.consume();
            return;
        }

        // Ignore game actions if paused or game over
        if (isPaused || isGameOver) {
            event.consume();
            return;
        }

        // Game action key mappings
        switch (code) {
            case LEFT, A -> {
                ViewData result = onLeftEvent(new MoveEvent(EventType.LEFT, EventSource.USER));
                if (guiController != null) {
                    guiController.refreshBrick(result);
                    guiController.playMoveSound();
                }
                if (event.getEventType() == KeyEvent.KEY_PRESSED) {
                    guiController.getSlidingState().startLeftSlide();
                }
            }
            case RIGHT, D -> {
                ViewData result = onRightEvent(new MoveEvent(EventType.RIGHT, EventSource.USER));
                if (guiController != null) {
                    guiController.refreshBrick(result);
                    guiController.playMoveSound();
                }
                if (event.getEventType() == KeyEvent.KEY_PRESSED) {
                    guiController.getSlidingState().startRightSlide();
                }
            }
            case UP, W, SHIFT -> {
                ViewData result = onRotateEvent(new MoveEvent(EventType.ROTATE, EventSource.USER));
                if (guiController != null) {
                    guiController.refreshBrick(result);
                    guiController.playRotationSound();
                }
            }
            case DOWN, S -> {
                DownData result = onDownEvent(new MoveEvent(EventType.DOWN, EventSource.USER));
                if (result != null && guiController != null) {
                    guiController.handleDownResult(result);
                }
                if (event.getEventType() == KeyEvent.KEY_PRESSED) {
                    guiController.getSlidingState().startDownSlide();
                }
            }
            case SPACE -> {
                handleHardDrop(guiController);
            }
            case C -> {
                handleHoldPiece(guiController);
            }
            case Z -> {
                ViewData result = onRotateEvent(new MoveEvent(EventType.ROTATE_LEFT, EventSource.USER));
                if (guiController != null) {
                    guiController.refreshBrick(result);
                    guiController.playRotationSound();
                }
            }
            case R -> {
                guiController.newGame();
            }
        }
        event.consume();
    }

    /**
     * Default implementation for handling key released events.
     * Stops sliding movement when keys are released.
     *
     * @param event The JavaFX KeyEvent
     * @param slidingState Current sliding state to update
     */
    default void handleKeyReleased(KeyEvent event, SlidingState slidingState) {
        if (event == null || slidingState == null) return;

        KeyCode code = event.getCode();
        switch (code) {
            case LEFT, A -> slidingState.stopLeftSlide();
            case RIGHT, D -> slidingState.stopRightSlide();
            case DOWN, S -> slidingState.stopDownSlide();
        }
    }

    /**
     * Handles continuous sliding movement based on current sliding state.
     * Implements timed repeat for held keys with configurable delays.
     *
     * @param slidingState Current sliding movement state
     * @param isPaused Whether game is paused
     * @param isGameOver Whether game is over
     * @param guiController GUI controller for visual updates
     */
    default void handleSlidingMovement(SlidingState slidingState, boolean isPaused, boolean isGameOver, GuiController guiController) {
        if (isPaused || isGameOver || slidingState == null) return;

        long now = System.currentTimeMillis();

        // Handle left sliding with timing
        if (slidingState.leftSliding) {
            long held = now - slidingState.leftSlideStartTime;
            if (held >= SLIDE_INITIAL_DELAY &&
                    (slidingState.lastLeftSlideTime == 0 ||
                            now - slidingState.lastLeftSlideTime >= SLIDE_REPEAT_DELAY)) {
                slidingState.lastLeftSlideTime = now;
                ViewData result = onLeftEvent(new MoveEvent(EventType.LEFT, EventSource.USER));
                if (guiController != null) {
                    guiController.refreshBrick(result);
                    if (now % 3 == 0) { // Play sound every 3rd movement to avoid annoyance
                        guiController.playMoveSound();
                    }
                }
            }
        }

        // Handle right sliding with timing
        if (slidingState.rightSliding) {
            long held = now - slidingState.rightSlideStartTime;
            if (held >= SLIDE_INITIAL_DELAY &&
                    (slidingState.lastRightSlideTime == 0 ||
                            now - slidingState.lastRightSlideTime >= SLIDE_REPEAT_DELAY)) {
                slidingState.lastRightSlideTime = now;
                ViewData result = onRightEvent(new MoveEvent(EventType.RIGHT, EventSource.USER));
                if (guiController != null) {
                    guiController.refreshBrick(result);
                    if (now % 3 == 0) { // Play sound every 3rd movement to avoid annoyance
                        guiController.playMoveSound();
                    }
                }
            }
        }

        // Handle down sliding (soft drop) with timing
        if (slidingState.downSliding) {
            long held = now - slidingState.downSlideStartTime;
            if (held >= HARD_DROP_DELAY &&
                    (slidingState.lastDownSlideTime == 0 ||
                            now - slidingState.lastDownSlideTime >= SOFT_DROP_INTERVAL)) {
                slidingState.lastDownSlideTime = now;
                DownData result = onDownEvent(new MoveEvent(EventType.DOWN, EventSource.USER));
                if (result != null && guiController != null) {
                    guiController.handleDownResult(result);
                }
            }
        }
    }

    /**
     * Handles hard drop (instant drop to bottom) with safety limits.
     *
     * @param guiController GUI controller for visual updates
     */
    private void handleHardDrop(GuiController guiController) {
        if (guiController == null) return;

        boolean moved;
        int dropCount = 0;
        final int MAX_DROP_ATTEMPTS = 20;

        do {
            DownData result = onDownEvent(new MoveEvent(EventType.DOWN, EventSource.USER));
            moved = result != null && !result.isLocked();

            if (result != null) {
                guiController.handleDownResult(result);
            }

            dropCount++;
            if (dropCount >= MAX_DROP_ATTEMPTS) {
                System.out.println("DEBUG: Hard drop safety limit reached");
                break;
            }

            try {
                Thread.sleep(HARD_DROP_DELAY);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        } while (moved);

        System.out.println("DEBUG: Hard drop completed in " + dropCount + " moves");

        SoundManager.playSound(SoundManager.SOUND_QUICK_JUMP);
    }

    /**
     * Handles hold piece functionality (not implemented in current version).
     *
     * @param guiController GUI controller for visual updates
     */
    private void handleHoldPiece(GuiController guiController) {
        if (guiController != null) {
            SoundManager.playSound(SoundManager.SOUND_QUICK_JUMP);
            System.out.println("DEBUG: Hold piece functionality not implemented");
        }
    }

    /**
     * Toggles sound mute state and manages background music.
     *
     * @param guiController GUI controller for status updates
     */
    private void toggleSoundMute(GuiController guiController) {
        boolean currentlyEnabled = SoundManager.isSoundsEnabled();
        SoundManager.setSoundsEnabled(!currentlyEnabled);

        if (!currentlyEnabled) {
            SoundManager.startGameMusic();
            System.out.println("DEBUG: Sound unmuted - Background music started");
        } else {
            SoundManager.stopBackgroundMusic();
            System.out.println("DEBUG: Sound muted - Background music stopped");
        }

        if (guiController != null) {
            System.out.println("Sound " + (SoundManager.isSoundsEnabled() ? "ON" : "OFF"));
        }
    }

    /**
     * Decreases volume for both music and sound effects.
     *
     * @param guiController GUI controller for status updates
     */
    private void decreaseVolume(GuiController guiController) {
        if (!SoundManager.isSoundsEnabled()) {
            System.out.println("DEBUG: Sound is muted - unmute first to adjust volume");
            return;
        }

        double currentMusicVolume = getCurrentMusicVolume();
        double currentSoundVolume = getCurrentSoundVolume();

        double newMusicVolume = Math.max(0.0, currentMusicVolume - 0.1);
        double newSoundVolume = Math.max(0.0, currentSoundVolume - 0.1);

        SoundManager.setMusicVolume(newMusicVolume);
        SoundManager.setSoundVolume(newSoundVolume);

        System.out.println("DEBUG: Volume decreased - Music: " + String.format("%.1f", newMusicVolume) +
                ", Sound: " + String.format("%.1f", newSoundVolume));

        SoundManager.playSound(SoundManager.SOUND_QUICK_JUMP);

        if (guiController != null) {
            System.out.println("Volume: Music " + String.format("%.0f%%", newMusicVolume * 100) +
                    ", Sound " + String.format("%.0f%%", newSoundVolume * 100));
        }
    }

    /**
     * Increases volume for both music and sound effects.
     *
     * @param guiController GUI controller for status updates
     */
    private void increaseVolume(GuiController guiController) {
        if (!SoundManager.isSoundsEnabled()) {
            System.out.println("DEBUG: Sound is muted - unmute first to adjust volume");
            return;
        }

        double currentMusicVolume = getCurrentMusicVolume();
        double currentSoundVolume = getCurrentSoundVolume();

        double newMusicVolume = Math.min(1.0, currentMusicVolume + 0.1);
        double newSoundVolume = Math.min(1.0, currentSoundVolume + 0.1);

        SoundManager.setMusicVolume(newMusicVolume);
        SoundManager.setSoundVolume(newSoundVolume);

        System.out.println("DEBUG: Volume increased - Music: " + String.format("%.1f", newMusicVolume) +
                ", Sound: " + String.format("%.1f", newSoundVolume));

        SoundManager.playSound(SoundManager.SOUND_QUICK_JUMP);

        if (guiController != null) {
            System.out.println("Volume: Music " + String.format("%.0f%%", newMusicVolume * 100) +
                    ", Sound " + String.format("%.0f%%", newSoundVolume * 100));
        }
    }

    /**
     * Gets current music volume level.
     *
     * @return Current music volume (0.0-1.0)
     */
    private double getCurrentMusicVolume() {
        return SoundManager.isSoundsEnabled() ? 0.5 : 0.0;
    }

    /**
     * Gets current sound effects volume level.
     *
     * @return Current sound effects volume (0.0-1.0)
     */
    private double getCurrentSoundVolume() {
        return SoundManager.isSoundsEnabled() ? 0.7 : 0.0;
    }

    /**
     * Inner class representing the state of sliding movement for continuous input.
     * Tracks timing and direction of held keys for smooth movement mechanics.
     */
    class SlidingState {
        /** Indicates if left sliding is currently active */
        public boolean leftSliding = false;

        /** Indicates if right sliding is currently active */
        public boolean rightSliding = false;

        /** Indicates if down sliding is currently active */
        public boolean downSliding = false;

        /** Timestamp when left sliding started */
        public long leftSlideStartTime = 0;

        /** Timestamp when right sliding started */
        public long rightSlideStartTime = 0;

        /** Timestamp when down sliding started */
        public long downSlideStartTime = 0;

        /** Timestamp of the last left slide movement */
        public long lastLeftSlideTime = 0;

        /** Timestamp of the last right slide movement */
        public long lastRightSlideTime = 0;

        /** Timestamp of the last down slide movement */
        public long lastDownSlideTime = 0;

        /**
         * Constructs a new SlidingState with all values initialized to default.
         */
        public SlidingState() {
        }

        /**
         * Resets all sliding state to default (no active sliding).
         */
        public void reset() {
            leftSliding = false;
            rightSliding = false;
            downSliding = false;
            leftSlideStartTime = 0;
            rightSlideStartTime = 0;
            downSlideStartTime = 0;
            lastLeftSlideTime = 0;
            lastRightSlideTime = 0;
            lastDownSlideTime = 0;
        }

        /**
         * Starts left sliding movement and records start time.
         */
        public void startLeftSlide() {
            leftSliding = true;
            leftSlideStartTime = System.currentTimeMillis();
            lastLeftSlideTime = leftSlideStartTime;
        }

        /**
         * Starts right sliding movement and records start time.
         */
        public void startRightSlide() {
            rightSliding = true;
            rightSlideStartTime = System.currentTimeMillis();
            lastRightSlideTime = rightSlideStartTime;
        }

        /**
         * Starts down sliding (soft drop) movement and records start time.
         */
        public void startDownSlide() {
            downSliding = true;
            downSlideStartTime = System.currentTimeMillis();
            lastDownSlideTime = downSlideStartTime;
        }

        /**
         * Stops left sliding movement and resets timing.
         */
        public void stopLeftSlide() {
            leftSliding = false;
            leftSlideStartTime = 0;
            lastLeftSlideTime = 0;
        }

        /**
         * Stops right sliding movement and resets timing.
         */
        public void stopRightSlide() {
            rightSliding = false;
            rightSlideStartTime = 0;
            lastRightSlideTime = 0;
        }

        /**
         * Stops down sliding movement and resets timing.
         */
        public void stopDownSlide() {
            downSliding = false;
            downSlideStartTime = 0;
            lastDownSlideTime = 0;
        }

        /**
         * Gets the initial delay before sliding repetition begins.
         *
         * @return Initial delay in milliseconds
         */
        public int getInitialDelay() { return SLIDE_INITIAL_DELAY; }

        /**
         * Gets the repeat interval for sliding movement.
         *
         * @return Repeat interval in milliseconds
         */
        public int getRepeatInterval() { return SLIDE_REPEAT_DELAY; }

        /**
         * Gets the timeline interval for sliding checks.
         *
         * @return Timeline interval in milliseconds
         */
        public int getTimelineInterval() { return SLIDE_TIMELINE_INTERVAL; }

        /**
         * Gets the hard drop delay (immediate for this implementation).
         *
         * @return Hard drop delay in milliseconds
         */
        public long getHardDropDelay() { return HARD_DROP_DELAY; }

        /**
         * Gets the soft drop interval for continuous downward movement.
         *
         * @return Soft drop interval in milliseconds
         */
        public long getSoftDropInterval() { return SOFT_DROP_INTERVAL; }

        /**
         * Checks if any sliding direction is currently active.
         *
         * @return true if any direction is sliding, false otherwise
         */
        public boolean isAnySlidingActive() {
            return leftSliding || rightSliding || downSliding;
        }

        /**
         * Gets a string representation of active sliding directions.
         *
         * @return Space-separated string of active directions (e.g., "LEFT RIGHT")
         */
        public String getActiveSlidingDirections() {
            StringBuilder sb = new StringBuilder();
            if (leftSliding) sb.append("LEFT ");
            if (rightSliding) sb.append("RIGHT ");
            if (downSliding) sb.append("DOWN ");
            return sb.toString().trim();
        }

        /**
         * Sets left movement pressed state (convenience method).
         *
         * @param pressed true to start left slide, false to stop
         */
        public void setMoveLeftPressed(boolean pressed) {
            if (pressed) {
                startLeftSlide();
            } else {
                stopLeftSlide();
            }
        }

        /**
         * Sets right movement pressed state (convenience method).
         *
         * @param pressed true to start right slide, false to stop
         */
        public void setMoveRightPressed(boolean pressed) {
            if (pressed) {
                startRightSlide();
            } else {
                stopRightSlide();
            }
        }

        /**
         * Sets down movement pressed state (convenience method).
         *
         * @param pressed true to start down slide, false to stop
         */
        public void setMoveDownPressed(boolean pressed) {
            if (pressed) {
                startDownSlide();
            } else {
                stopDownSlide();
            }
        }

        /**
         * Checks if left movement is currently pressed.
         *
         * @return true if left slide is active, false otherwise
         */
        public boolean isMoveLeftPressed() {
            return leftSliding;
        }

        /**
         * Checks if right movement is currently pressed.
         *
         * @return true if right slide is active, false otherwise
         */
        public boolean isMoveRightPressed() {
            return rightSliding;
        }

        /**
         * Checks if down movement is currently pressed.
         *
         * @return true if down slide is active, false otherwise
         */
        public boolean isMoveDownPressed() {
            return downSliding;
        }
    }

    /**
     * Creates a default SlidingState instance.
     *
     * @return New SlidingState instance
     */
    static SlidingState createDefaultSlidingState() {
        return new SlidingState();
    }

    /**
     * Logs sliding timing constants for debugging purposes.
     */
    static void logSlidingTimingInfo() {
        System.out.println("=== Sliding Timing Constants ===");
        System.out.println("Initial Delay: " + SLIDE_INITIAL_DELAY + "ms");
        System.out.println("Repeat Delay: " + SLIDE_REPEAT_DELAY + "ms");
        System.out.println("Timeline Interval: " + SLIDE_TIMELINE_INTERVAL + "ms");
        System.out.println("Hard Drop Delay: " + HARD_DROP_DELAY + "ms");
        System.out.println("Soft Drop Interval: " + SOFT_DROP_INTERVAL + "ms");
        System.out.println("================================");
    }
}