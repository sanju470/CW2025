package com.comp2042;

import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

/**
 * Interface to handle game input events and manage game flow.
 * All user input should be forwarded to the implementing GameController,
 * which will handle movement, rotation, and piece locking safely.
 * Now includes key handling logic for better separation of concerns.
 */
public interface InputEventListener {
    // ============================
    // Sliding Timing Constants - MOVED HERE
    // ============================
    int SLIDE_INITIAL_DELAY = 200;   // ms before sliding starts
    int SLIDE_REPEAT_DELAY = 50;     // ms between slide movements
    int SLIDE_TIMELINE_INTERVAL = 16; // ms for timeline updates (~60fps)
    long HARD_DROP_DELAY = 0;        // ms delay for hard drop (instant)
    long SOFT_DROP_INTERVAL = 50;    // ms between soft drop movements

    /**
     * Called when the DOWN key is pressed or when auto-drop triggers.
     * Should move the current piece down if possible or lock it if it cannot move.
     *
     * @param event MoveEvent containing the source of the event
     * @return DownData containing the updated view data, cleared rows, and board matrix
     */
    DownData onDownEvent(MoveEvent event);

    /**
     * Called when the LEFT key is pressed.
     * Should move the current piece left if the move is valid.
     *
     * @param event MoveEvent containing the source of the event
     * @return ViewData of the current piece after the move
     */
    ViewData onLeftEvent(MoveEvent event);

    /**
     * Called when the RIGHT key is pressed.
     * Should move the current piece right if the move is valid.
     *
     * @param event MoveEvent containing the source of the event
     * @return ViewData of the current piece after the move
     */
    ViewData onRightEvent(MoveEvent event);

    /**
     * Called when the ROTATE key is pressed.
     * Should rotate the current piece if the rotation is valid.
     *
     * @param event MoveEvent containing the source of the event
     * @return ViewData of the current piece after rotation
     */
    ViewData onRotateEvent(MoveEvent event);

    /**
     * Called to start a new game.
     * Should reset the board and spawn the first piece.
     */
    void createNewGame();

    /**
     * Called to spawn the next piece after the current one locks.
     * The implementing class should ensure the piece is valid and updates the view.
     *
     * @return ViewData of the new piece
     */
    ViewData spawnNextPiece();

    // ============================
    // Key Handling Logic
    // ============================

    /**
     * Handles key pressed events and delegates to appropriate methods
     *
     * @param event The key event to handle
     * @param isPaused Whether the game is currently paused
     * @param isGameOver Whether the game is over
     * @param guiController Reference to GUI controller for UI operations
     */
    default void handleKeyPressed(KeyEvent event, boolean isPaused, boolean isGameOver, GuiController guiController) {
        if (event == null) return;
        KeyCode code = event.getCode();

        // Handle global commands regardless of game state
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

        // Handle sound controls regardless of game state
        if (code == KeyCode.M) {
            // M: Toggle sound mute/unmute
            toggleSoundMute(guiController);
            event.consume();
            return;
        }
        if (code == KeyCode.BRACELEFT || code == KeyCode.MINUS) {
            // [ or -: Decrease volume
            decreaseVolume(guiController);
            event.consume();
            return;
        }
        if (code == KeyCode.BRACERIGHT || code == KeyCode.EQUALS) {
            // ] or =: Increase volume
            increaseVolume(guiController);
            event.consume();
            return;
        }

        // Ignore game input if paused or game over
        if (isPaused || isGameOver) {
            event.consume();
            return;
        }

        // Handle game input
        switch (code) {
            case LEFT, A -> {
                ViewData result = onLeftEvent(new MoveEvent(EventType.LEFT, EventSource.USER));
                if (guiController != null) {
                    guiController.refreshBrick(result);
                    guiController.playMoveSound(); // Play move sound
                }
                // Start sliding for left movement
                if (event.getEventType() == KeyEvent.KEY_PRESSED) {
                    guiController.getSlidingState().startLeftSlide();
                }
            }
            case RIGHT, D -> {
                ViewData result = onRightEvent(new MoveEvent(EventType.RIGHT, EventSource.USER));
                if (guiController != null) {
                    guiController.refreshBrick(result);
                    guiController.playMoveSound(); // Play move sound
                }
                // Start sliding for right movement
                if (event.getEventType() == KeyEvent.KEY_PRESSED) {
                    guiController.getSlidingState().startRightSlide();
                }
            }
            case UP, W, SHIFT -> {
                ViewData result = onRotateEvent(new MoveEvent(EventType.ROTATE, EventSource.USER));
                if (guiController != null) {
                    guiController.refreshBrick(result);
                    guiController.playRotationSound(); // Play rotation sound
                }
            }
            case DOWN, S -> {
                DownData result = onDownEvent(new MoveEvent(EventType.DOWN, EventSource.USER));
                if (result != null && guiController != null) {
                    guiController.handleDownResult(result);
                    // Note: Landing sound is played in handleDownResult when piece locks
                }
                // Start sliding for down movement (soft drop)
                if (event.getEventType() == KeyEvent.KEY_PRESSED) {
                    guiController.getSlidingState().startDownSlide();
                }
            }
            case SPACE -> {
                // Hard drop - move down until locked
                handleHardDrop(guiController);
            }
            case C -> {
                // Hold piece (if implemented)
                handleHoldPiece(guiController);
            }
            case Z -> {
                // Rotate counter-clockwise
                ViewData result = onRotateEvent(new MoveEvent(EventType.ROTATE_LEFT, EventSource.USER));
                if (guiController != null) {
                    guiController.refreshBrick(result);
                    guiController.playRotationSound(); // Play rotation sound
                }
            }
            case R -> {
                // Restart game
                guiController.newGame();
            }
        }
        event.consume();
    }

    /**
     * Handles key released events for sliding movement
     *
     * @param event The key event to handle
     * @param slidingState Sliding state to update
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
     * Handles sliding movement for continuous key presses using the timing constants
     *
     * @param slidingState Current sliding state
     * @param isPaused Whether the game is paused
     * @param isGameOver Whether the game is over
     * @param guiController Reference to GUI controller
     */
    default void handleSlidingMovement(SlidingState slidingState, boolean isPaused, boolean isGameOver, GuiController guiController) {
        if (isPaused || isGameOver || slidingState == null) return;

        long now = System.currentTimeMillis();

        // Handle left movement sliding using SLIDE_INITIAL_DELAY and SLIDE_REPEAT_DELAY
        if (slidingState.leftSliding) {
            long held = now - slidingState.leftSlideStartTime;
            if (held >= SLIDE_INITIAL_DELAY &&
                    (slidingState.lastLeftSlideTime == 0 ||
                            now - slidingState.lastLeftSlideTime >= SLIDE_REPEAT_DELAY)) {
                slidingState.lastLeftSlideTime = now;
                ViewData result = onLeftEvent(new MoveEvent(EventType.LEFT, EventSource.USER));
                if (guiController != null) {
                    guiController.refreshBrick(result);
                    // Play move sound for sliding movement (but less frequently to avoid sound spam)
                    if (now % 3 == 0) { // Only play sound every 3rd slide to reduce spam
                        guiController.playMoveSound();
                    }
                }
            }
        }

        // Handle right movement sliding using SLIDE_INITIAL_DELAY and SLIDE_REPEAT_DELAY
        if (slidingState.rightSliding) {
            long held = now - slidingState.rightSlideStartTime;
            if (held >= SLIDE_INITIAL_DELAY &&
                    (slidingState.lastRightSlideTime == 0 ||
                            now - slidingState.lastRightSlideTime >= SLIDE_REPEAT_DELAY)) {
                slidingState.lastRightSlideTime = now;
                ViewData result = onRightEvent(new MoveEvent(EventType.RIGHT, EventSource.USER));
                if (guiController != null) {
                    guiController.refreshBrick(result);
                    // Play move sound for sliding movement (but less frequently to avoid sound spam)
                    if (now % 3 == 0) { // Only play sound every 3rd slide to reduce spam
                        guiController.playMoveSound();
                    }
                }
            }
        }

        // Handle down movement sliding (soft drop) using SOFT_DROP_INTERVAL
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
     * Handles hard drop - moves piece down until it locks using HARD_DROP_DELAY
     */
    private void handleHardDrop(GuiController guiController) {
        if (guiController == null) return;

        boolean moved;
        int dropCount = 0;
        final int MAX_DROP_ATTEMPTS = 20; // Safety limit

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

            // Small delay for hard drop to prevent infinite loops
            try {
                Thread.sleep(HARD_DROP_DELAY);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        } while (moved);

        System.out.println("DEBUG: Hard drop completed in " + dropCount + " moves");

        // Play a sound for hard drop completion
        SoundManager.playSound(SoundManager.SOUND_QUICK_JUMP);
    }

    /**
     * Handles hold piece functionality (to be implemented by concrete classes)
     */
    private void handleHoldPiece(GuiController guiController) {
        // This would be implemented by the concrete class
        // For now, it's a placeholder for hold piece functionality
        if (guiController != null) {
            // Play a sound for hold action
            SoundManager.playSound(SoundManager.SOUND_QUICK_JUMP);
            // Could show a notification that hold is not implemented
            System.out.println("DEBUG: Hold piece functionality not implemented");
        }
    }

    /**
     * Toggle sound mute/unmute
     */
    private void toggleSoundMute(GuiController guiController) {
        boolean currentlyEnabled = SoundManager.isSoundsEnabled();
        SoundManager.setSoundsEnabled(!currentlyEnabled);

        if (!currentlyEnabled) {
            // If we're enabling sounds, start background music
            SoundManager.startGameMusic();
            System.out.println("DEBUG: Sound unmuted - Background music started");
        } else {
            // If we're disabling sounds, stop background music
            SoundManager.stopBackgroundMusic();
            System.out.println("DEBUG: Sound muted - Background music stopped");
        }

        // Optional: Show a quick notification
        if (guiController != null) {
            // You could add a visual notification here showing "Sound: ON/OFF"
            System.out.println("Sound " + (SoundManager.isSoundsEnabled() ? "ON" : "OFF"));
        }
    }

    /**
     * Decrease volume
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

        // Play a sound to indicate volume change (use quick jump sound for feedback)
        SoundManager.playSound(SoundManager.SOUND_QUICK_JUMP);

        // Optional: Show volume level notification
        if (guiController != null) {
            System.out.println("Volume: Music " + String.format("%.0f%%", newMusicVolume * 100) +
                    ", Sound " + String.format("%.0f%%", newSoundVolume * 100));
        }
    }

    /**
     * Increase volume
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

        // Play a sound to indicate volume change (use quick jump sound for feedback)
        SoundManager.playSound(SoundManager.SOUND_QUICK_JUMP);

        // Optional: Show volume level notification
        if (guiController != null) {
            System.out.println("Volume: Music " + String.format("%.0f%%", newMusicVolume * 100) +
                    ", Sound " + String.format("%.0f%%", newSoundVolume * 100));
        }
    }

    /**
     * Get current music volume (placeholder - you might want to store this elsewhere)
     */
    private double getCurrentMusicVolume() {
        // In a real implementation, you might store this in a configuration file
        // or have SoundManager track the current volume
        // For now, we'll use a simple approach - you can enhance this later
        return SoundManager.isSoundsEnabled() ? 0.5 : 0.0; // Default volume when enabled
    }

    /**
     * Get current sound volume (placeholder - you might want to store this elsewhere)
     */
    private double getCurrentSoundVolume() {
        // In a real implementation, you might store this in a configuration file
        // or have SoundManager track the current volume
        // For now, we'll use a simple approach - you can enhance this later
        return SoundManager.isSoundsEnabled() ? 0.7 : 0.0; // Default volume when enabled
    }

    // ============================
    // Sliding State Inner Class
    // ============================

    /**
     * Inner class to manage sliding movement state using the timing constants
     */
    class SlidingState {
        public boolean leftSliding = false;
        public boolean rightSliding = false;
        public boolean downSliding = false;
        public long leftSlideStartTime = 0;
        public long rightSlideStartTime = 0;
        public long downSlideStartTime = 0;
        public long lastLeftSlideTime = 0;
        public long lastRightSlideTime = 0;
        public long lastDownSlideTime = 0;

        public SlidingState() {
            // Uses the constants defined in the interface
        }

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

        public void startLeftSlide() {
            leftSliding = true;
            leftSlideStartTime = System.currentTimeMillis();
            lastLeftSlideTime = leftSlideStartTime;
        }

        public void startRightSlide() {
            rightSliding = true;
            rightSlideStartTime = System.currentTimeMillis();
            lastRightSlideTime = rightSlideStartTime;
        }

        public void startDownSlide() {
            downSliding = true;
            downSlideStartTime = System.currentTimeMillis();
            lastDownSlideTime = downSlideStartTime;
        }

        public void stopLeftSlide() {
            leftSliding = false;
            leftSlideStartTime = 0;
            lastLeftSlideTime = 0;
        }

        public void stopRightSlide() {
            rightSliding = false;
            rightSlideStartTime = 0;
            lastRightSlideTime = 0;
        }

        public void stopDownSlide() {
            downSliding = false;
            downSlideStartTime = 0;
            lastDownSlideTime = 0;
        }

        // Getters for the timing constants
        public int getInitialDelay() { return SLIDE_INITIAL_DELAY; }
        public int getRepeatInterval() { return SLIDE_REPEAT_DELAY; }
        public int getTimelineInterval() { return SLIDE_TIMELINE_INTERVAL; }
        public long getHardDropDelay() { return HARD_DROP_DELAY; }
        public long getSoftDropInterval() { return SOFT_DROP_INTERVAL; }

        /**
         * Check if any sliding movement is active
         */
        public boolean isAnySlidingActive() {
            return leftSliding || rightSliding || downSliding;
        }

        /**
         * Get active sliding directions for debugging
         */
        public String getActiveSlidingDirections() {
            StringBuilder sb = new StringBuilder();
            if (leftSliding) sb.append("LEFT ");
            if (rightSliding) sb.append("RIGHT ");
            if (downSliding) sb.append("DOWN ");
            return sb.toString().trim();
        }

        // ===========================================
        // ADDED MISSING METHODS FOR COMPILATION
        // ===========================================

        /**
         * Set left movement pressed state
         */
        public void setMoveLeftPressed(boolean pressed) {
            if (pressed) {
                startLeftSlide();
            } else {
                stopLeftSlide();
            }
        }

        /**
         * Set right movement pressed state
         */
        public void setMoveRightPressed(boolean pressed) {
            if (pressed) {
                startRightSlide();
            } else {
                stopRightSlide();
            }
        }

        /**
         * Set down movement pressed state
         */
        public void setMoveDownPressed(boolean pressed) {
            if (pressed) {
                startDownSlide();
            } else {
                stopDownSlide();
            }
        }

        /**
         * Check if left movement is pressed
         */
        public boolean isMoveLeftPressed() {
            return leftSliding;
        }

        /**
         * Check if right movement is pressed
         */
        public boolean isMoveRightPressed() {
            return rightSliding;
        }

        /**
         * Check if down movement is pressed
         */
        public boolean isMoveDownPressed() {
            return downSliding;
        }
    }

    /**
     * Utility method to get default sliding state with timing constants
     */
    static SlidingState createDefaultSlidingState() {
        return new SlidingState();
    }

    /**
     * Utility method to log sliding timing information for debugging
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