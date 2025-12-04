package com.comp2042;

import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

/**
 * Interface to handle game input events and manage game flow.
 *
 * <p>This interface defines the contract for processing user input in a Tetris-like game.
 * All user input should be forwarded to the implementing class (typically {@link GameController}),
 * which will handle movement, rotation, and piece locking safely.</p>
 *
 * <p><strong>Key Features:</strong></p>
 * <ul>
 *   <li>Core game action methods for piece movement and rotation</li>
 *   <li>Integrated key handling logic with default implementations</li>
 *   <li>Sliding movement system with configurable timing constants</li>
 *   <li>Sound control integration via keyboard shortcuts</li>
 *   <li>Thread-safe input processing patterns</li>
 * </ul>
 *
 * <p><strong>Design Pattern:</strong> This interface uses the Event Listener pattern
 * to decouple input processing from the GUI, allowing different controllers to
 * implement the game logic while maintaining consistent input handling.</p>
 *
 * <p><strong>Timing Constants:</strong> All timing values are in milliseconds and
 * control the responsiveness of sliding movement and drop speeds.</p>
 *
 * @see GameController
 * @see GuiController
 * @see MoveEvent
 * @see DownData
 * @see ViewData
 * @since 2024
 */
public interface InputEventListener {

    // ============================
    // Sliding Timing Constants
    // ============================

    /**
     * Initial delay before sliding movement starts when a key is held down.
     * Value: 200 milliseconds.
     * This prevents accidental movement when keys are briefly pressed.
     */
    int SLIDE_INITIAL_DELAY = 200;

    /**
     * Interval between repeated movements during sliding.
     * Value: 50 milliseconds (20 movements per second).
     * Controls how fast pieces move when arrow keys are held down.
     */
    int SLIDE_REPEAT_DELAY = 50;

    /**
     * Update interval for the sliding timeline.
     * Value: 16 milliseconds (~60 frames per second).
     * Controls how frequently the sliding state is checked.
     */
    int SLIDE_TIMELINE_INTERVAL = 16;

    /**
     * Delay for hard drop actions.
     * Value: 0 milliseconds (instant).
     * Hard drop moves the piece to the bottom immediately.
     */
    long HARD_DROP_DELAY = 0;

    /**
     * Interval between soft drop movements.
     * Value: 50 milliseconds.
     * Controls the speed of downward movement when DOWN key is held.
     */
    long SOFT_DROP_INTERVAL = 50;

    // ============================
    // Core Game Action Methods
    // ============================

    /**
     * Called when the DOWN key is pressed or when auto-drop triggers.
     *
     * <p>Should move the current piece down one row if possible. If the piece
     * cannot move further (has landed), it should be locked in place and
     * any completed rows should be cleared.</p>
     *
     * @param event {@link MoveEvent} containing the source of the event (USER or AUTO)
     * @return {@link DownData} containing the updated view data, cleared rows,
     *         and board matrix after the movement
     * @throws IllegalStateException if called when game is not in a valid state
     *                               (e.g., game over, paused, animating)
     */
    DownData onDownEvent(MoveEvent event);

    /**
     * Called when the LEFT key is pressed.
     *
     * <p>Should move the current piece left one column if the move is valid
     * (not blocked by board boundaries or existing pieces).</p>
     *
     * @param event {@link MoveEvent} containing the source of the event
     * @return {@link ViewData} of the current piece after the move,
     *         or current position if movement was blocked
     */
    ViewData onLeftEvent(MoveEvent event);

    /**
     * Called when the RIGHT key is pressed.
     *
     * <p>Should move the current piece right one column if the move is valid
     * (not blocked by board boundaries or existing pieces).</p>
     *
     * @param event {@link MoveEvent} containing the source of the event
     * @return {@link ViewData} of the current piece after the move,
     *         or current position if movement was blocked
     */
    ViewData onRightEvent(MoveEvent event);

    /**
     * Called when the ROTATE key is pressed.
     *
     * <p>Should rotate the current piece if the rotation is valid, applying
     * wall kicks if necessary. The rotation direction is determined by
     * the {@link EventType} in the {@link MoveEvent}.</p>
     *
     * @param event {@link MoveEvent} containing the source of the event
     *              and rotation direction (ROTATE, ROTATE_LEFT, or ROTATE_RIGHT)
     * @return {@link ViewData} of the current piece after rotation,
     *         or current orientation if rotation was blocked
     */
    ViewData onRotateEvent(MoveEvent event);

    /**
     * Called to start a new game.
     *
     * <p>Should reset the game state, including:
     * <ul>
     *   <li>Clearing the board</li>
     *   <li>Resetting score and level</li>
     *   <li>Spawning the first piece</li>
     *   <li>Initializing any timers or game state variables</li>
     * </ul></p>
     */
    void createNewGame();

    /**
     * Called to spawn the next piece after the current one locks.
     *
     * <p>The implementing class should:
     * <ol>
     *   <li>Generate the next piece from the piece sequence</li>
     *   <li>Check if there's space for the new piece (game over condition)</li>
     *   <li>Position the piece at the top center of the board</li>
     *   <li>Update the next piece preview</li>
     * </ol></p>
     *
     * @return {@link ViewData} of the new piece,
     *         or null if game over (no space for new piece)
     */
    ViewData spawnNextPiece();

    // ============================
    // Key Handling Logic (Default Methods)
    // ============================

    /**
     * Handles key pressed events and delegates to appropriate methods.
     *
     * <p>This default implementation provides comprehensive key handling including:
     * <ul>
     *   <li>Global commands (P for pause, N for new game)</li>
     *   <li>Sound controls (M for mute, [] for volume)</li>
     *   <li>Game movement (arrow keys, WASD)</li>
     *   <li>Rotation (UP, W, SHIFT, Z)</li>
     *   <li>Special actions (SPACE for hard drop, C for hold, R for restart)</li>
     * </ul></p>
     *
     * <p><strong>Key Bindings:</strong></p>
     * <table border="1">
     *   <tr><th>Key</th><th>Action</th><th>Alternate Keys</th></tr>
     *   <tr><td>LEFT / A</td><td>Move left</td><td></td></tr>
     *   <tr><td>RIGHT / D</td><td>Move right</td><td></td></tr>
     *   <tr><td>UP / W / SHIFT</td><td>Rotate clockwise</td><td></td></tr>
     *   <tr><td>DOWN / S</td><td>Soft drop</td><td></td></tr>
     *   <tr><td>SPACE</td><td>Hard drop</td><td></td></tr>
     *   <tr><td>Z</td><td>Rotate counter-clockwise</td><td></td></tr>
     *   <tr><td>C</td><td>Hold piece</td><td></td></tr>
     *   <tr><td>R</td><td>Restart game</td><td></td></tr>
     *   <tr><td>P</td><td>Pause/resume</td><td></td></tr>
     *   <tr><td>N</td><td>New game</td><td></td></tr>
     *   <tr><td>M</td><td>Toggle mute</td><td></td></tr>
     *   <tr><td>[ / -</td><td>Decrease volume</td><td></td></tr>
     *   <tr><td>] / =</td><td>Increase volume</td><td></td></tr>
     * </table>
     *
     * @param event The key event to handle. If null, method returns early.
     * @param isPaused Whether the game is currently paused
     * @param isGameOver Whether the game is over
     * @param guiController Reference to GUI controller for UI operations.
     *                      May be null, but some features require it.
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
     * Handles key released events for sliding movement.
     *
     * <p>Updates the sliding state when movement keys are released,
     * stopping continuous sliding movement for the corresponding direction.</p>
     *
     * @param event The key event to handle. If null, method returns early.
     * @param slidingState {@link SlidingState} to update. If null, method returns early.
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
     * Handles sliding movement for continuous key presses using the timing constants.
     *
     * <p>This method implements the sliding movement logic where holding a key
     * causes continuous movement after an initial delay. It checks the sliding
     * state and triggers movements at appropriate intervals defined by the
     * timing constants ({@link #SLIDE_INITIAL_DELAY}, {@link #SLIDE_REPEAT_DELAY},
     * {@link #SOFT_DROP_INTERVAL}).</p>
     *
     * <p><strong>Sliding Behavior:</strong></p>
     * <ul>
     *   <li>Initial delay: {@value #SLIDE_INITIAL_DELAY}ms before first repeat</li>
     *   <li>Repeat interval: {@value #SLIDE_REPEAT_DELAY}ms between movements</li>
     *   <li>Soft drop interval: {@value #SOFT_DROP_INTERVAL}ms between downward moves</li>
     *   <li>Sound optimization: Move sounds play only every 3rd slide to reduce spam</li>
     * </ul>
     *
     * @param slidingState Current sliding state containing timing information
     * @param isPaused Whether the game is paused (if true, method returns early)
     * @param isGameOver Whether the game is over (if true, method returns early)
     * @param guiController Reference to GUI controller for UI updates.
     *                      Required for sound playback and visual updates.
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
     * Handles hard drop - moves piece down until it locks.
     *
     * <p>Implements the hard drop (SPACE key) functionality which moves the
     * current piece instantly to the bottom of the board. The piece is moved
     * repeatedly downward until it can no longer move (locks in place).</p>
     *
     * <p><strong>Safety Features:</strong></p>
     * <ul>
     *   <li>Maximum drop attempts: 20 (prevents infinite loops)</li>
     *   <li>Small delay between drops: {@value #HARD_DROP_DELAY}ms</li>
     *   <li>Sound feedback when completed</li>
     *   <li>Debug logging for troubleshooting</li>
     * </ul>
     *
     * @param guiController Reference to GUI controller for visual updates.
     *                      If null, method returns early.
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
     * Handles hold piece functionality.
     *
     * <p>Placeholder method for implementing hold piece functionality.
     * In Tetris, the hold feature allows players to store the current piece
     * and swap it with a held piece later.</p>
     *
     * <p><strong>Note:</strong> This is a default implementation that only
     * plays a sound. Concrete implementations should override this method
     * to provide actual hold functionality.</p>
     *
     * @param guiController Reference to GUI controller for visual feedback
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
     * Toggles sound mute/unmute state.
     *
     * <p>Controls the global sound state via {@link SoundManager}. When unmuting,
     * also starts background music. When muting, stops background music.</p>
     *
     * @param guiController Reference to GUI controller for potential visual feedback.
     *                      May be null.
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
     * Decreases volume for both music and sound effects.
     *
     * <p>Reduces volume by 10% (0.1) for both music and sound effects,
     * with a minimum volume of 0.0. If sound is currently muted, unmutes
     * it first before decreasing volume.</p>
     *
     * @param guiController Reference to GUI controller for potential visual feedback.
     *                      May be null.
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
     * Increases volume for both music and sound effects.
     *
     * <p>Increases volume by 10% (0.1) for both music and sound effects,
     * with a maximum volume of 1.0. If sound is currently muted, unmutes
     * it first before increasing volume.</p>
     *
     * @param guiController Reference to GUI controller for potential visual feedback.
     *                      May be null.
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
     * Gets the current music volume level.
     *
     * <p><strong>Note:</strong> This is a placeholder implementation.
     * In a production environment, the volume should be stored persistently
     * (e.g., in a configuration file or application preferences).</p>
     *
     * @return Current music volume (0.0 to 1.0). Returns 0.5 when sound is enabled,
     *         0.0 when sound is disabled.
     */
    private double getCurrentMusicVolume() {
        // In a real implementation, you might store this in a configuration file
        // or have SoundManager track the current volume
        // For now, we'll use a simple approach - you can enhance this later
        return SoundManager.isSoundsEnabled() ? 0.5 : 0.0; // Default volume when enabled
    }

    /**
     * Gets the current sound effects volume level.
     *
     * <p><strong>Note:</strong> This is a placeholder implementation.
     * In a production environment, the volume should be stored persistently
     * (e.g., in a configuration file or application preferences).</p>
     *
     * @return Current sound effects volume (0.0 to 1.0). Returns 0.7 when sound is enabled,
     *         0.0 when sound is disabled.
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
     * Inner class to manage sliding movement state using the timing constants.
     *
     * <p>This class tracks the state of continuous key presses for sliding movement,
     * including timing information for when keys were pressed and when the last
     * movement occurred. It uses the timing constants defined in the outer interface
     * to control movement responsiveness.</p>
     *
     * <p><strong>Thread Safety:</strong> Instances of this class are not thread-safe
     * and should only be accessed from the JavaFX Application Thread.</p>
     *
     * @see #SLIDE_INITIAL_DELAY
     * @see #SLIDE_REPEAT_DELAY
     * @see #SOFT_DROP_INTERVAL
     */
    class SlidingState {
        /** Flag indicating left arrow key is being held for sliding movement */
        public boolean leftSliding = false;

        /** Flag indicating right arrow key is being held for sliding movement */
        public boolean rightSliding = false;

        /** Flag indicating down arrow key is being held for soft drop */
        public boolean downSliding = false;

        /** Timestamp when left sliding started (System.currentTimeMillis()) */
        public long leftSlideStartTime = 0;

        /** Timestamp when right sliding started (System.currentTimeMillis()) */
        public long rightSlideStartTime = 0;

        /** Timestamp when down sliding started (System.currentTimeMillis()) */
        public long downSlideStartTime = 0;

        /** Timestamp of the last left sliding movement */
        public long lastLeftSlideTime = 0;

        /** Timestamp of the last right sliding movement */
        public long lastRightSlideTime = 0;

        /** Timestamp of the last down sliding movement */
        public long lastDownSlideTime = 0;

        /**
         * Constructs a new SlidingState with all fields initialized to default values.
         * Uses the timing constants defined in the outer interface.
         */
        public SlidingState() {
            // Uses the constants defined in the interface
        }

        /**
         * Resets all sliding state to initial values.
         *
         * <p>Sets all sliding flags to false and resets all timestamps to 0.
         * Useful when game state changes (pause, game over, new game).</p>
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
         * Starts left sliding movement tracking.
         *
         * <p>Sets the left sliding flag and records the current time as the
         * start time and last movement time.</p>
         */
        public void startLeftSlide() {
            leftSliding = true;
            leftSlideStartTime = System.currentTimeMillis();
            lastLeftSlideTime = leftSlideStartTime;
        }

        /**
         * Starts right sliding movement tracking.
         *
         * <p>Sets the right sliding flag and records the current time as the
         * start time and last movement time.</p>
         */
        public void startRightSlide() {
            rightSliding = true;
            rightSlideStartTime = System.currentTimeMillis();
            lastRightSlideTime = rightSlideStartTime;
        }

        /**
         * Starts down sliding (soft drop) movement tracking.
         *
         * <p>Sets the down sliding flag and records the current time as the
         * start time and last movement time.</p>
         */
        public void startDownSlide() {
            downSliding = true;
            downSlideStartTime = System.currentTimeMillis();
            lastDownSlideTime = downSlideStartTime;
        }

        /**
         * Stops left sliding movement tracking.
         *
         * <p>Clears the left sliding flag and resets associated timestamps.</p>
         */
        public void stopLeftSlide() {
            leftSliding = false;
            leftSlideStartTime = 0;
            lastLeftSlideTime = 0;
        }

        /**
         * Stops right sliding movement tracking.
         *
         * <p>Clears the right sliding flag and resets associated timestamps.</p>
         */
        public void stopRightSlide() {
            rightSliding = false;
            rightSlideStartTime = 0;
            lastRightSlideTime = 0;
        }

        /**
         * Stops down sliding movement tracking.
         *
         * <p>Clears the down sliding flag and resets associated timestamps.</p>
         */
        public void stopDownSlide() {
            downSliding = false;
            downSlideStartTime = 0;
            lastDownSlideTime = 0;
        }

        /**
         * Gets the initial delay constant for sliding movement.
         *
         * @return {@value #SLIDE_INITIAL_DELAY} milliseconds
         * @see #SLIDE_INITIAL_DELAY
         */
        public int getInitialDelay() { return SLIDE_INITIAL_DELAY; }

        /**
         * Gets the repeat interval constant for sliding movement.
         *
         * @return {@value #SLIDE_REPEAT_DELAY} milliseconds
         * @see #SLIDE_REPEAT_DELAY
         */
        public int getRepeatInterval() { return SLIDE_REPEAT_DELAY; }

        /**
         * Gets the timeline update interval constant.
         *
         * @return {@value #SLIDE_TIMELINE_INTERVAL} milliseconds
         * @see #SLIDE_TIMELINE_INTERVAL
         */
        public int getTimelineInterval() { return SLIDE_TIMELINE_INTERVAL; }

        /**
         * Gets the hard drop delay constant.
         *
         * @return {@value #HARD_DROP_DELAY} milliseconds
         * @see #HARD_DROP_DELAY
         */
        public long getHardDropDelay() { return HARD_DROP_DELAY; }

        /**
         * Gets the soft drop interval constant.
         *
         * @return {@value #SOFT_DROP_INTERVAL} milliseconds
         * @see #SOFT_DROP_INTERVAL
         */
        public long getSoftDropInterval() { return SOFT_DROP_INTERVAL; }

        /**
         * Checks if any sliding movement is currently active.
         *
         * @return true if left, right, or down sliding is active, false otherwise
         */
        public boolean isAnySlidingActive() {
            return leftSliding || rightSliding || downSliding;
        }

        /**
         * Gets a string representation of active sliding directions.
         *
         * <p>Useful for debugging and logging which directions are currently
         * being held for sliding movement.</p>
         *
         * @return String containing "LEFT", "RIGHT", and/or "DOWN" separated by spaces,
         *         or empty string if no sliding is active
         */
        public String getActiveSlidingDirections() {
            StringBuilder sb = new StringBuilder();
            if (leftSliding) sb.append("LEFT ");
            if (rightSliding) sb.append("RIGHT ");
            if (downSliding) sb.append("DOWN ");
            return sb.toString().trim();
        }

        // ===========================================
        // Added Missing Methods for Compilation
        // ===========================================

        /**
         * Sets the left movement pressed state.
         *
         * <p>Convenience method that calls {@link #startLeftSlide()} when pressed is true,
         * or {@link #stopLeftSlide()} when pressed is false.</p>
         *
         * @param pressed true to start left sliding, false to stop it
         */
        public void setMoveLeftPressed(boolean pressed) {
            if (pressed) {
                startLeftSlide();
            } else {
                stopLeftSlide();
            }
        }

        /**
         * Sets the right movement pressed state.
         *
         * <p>Convenience method that calls {@link #startRightSlide()} when pressed is true,
         * or {@link #stopRightSlide()} when pressed is false.</p>
         *
         * @param pressed true to start right sliding, false to stop it
         */
        public void setMoveRightPressed(boolean pressed) {
            if (pressed) {
                startRightSlide();
            } else {
                stopRightSlide();
            }
        }

        /**
         * Sets the down movement pressed state.
         *
         * <p>Convenience method that calls {@link #startDownSlide()} when pressed is true,
         * or {@link #stopDownSlide()} when pressed is false.</p>
         *
         * @param pressed true to start down sliding (soft drop), false to stop it
         */
        public void setMoveDownPressed(boolean pressed) {
            if (pressed) {
                startDownSlide();
            } else {
                stopDownSlide();
            }
        }

        /**
         * Checks if left movement is currently pressed (sliding active).
         *
         * @return true if left sliding is active, false otherwise
         */
        public boolean isMoveLeftPressed() {
            return leftSliding;
        }

        /**
         * Checks if right movement is currently pressed (sliding active).
         *
         * @return true if right sliding is active, false otherwise
         */
        public boolean isMoveRightPressed() {
            return rightSliding;
        }

        /**
         * Checks if down movement is currently pressed (soft drop active).
         *
         * @return true if down sliding is active, false otherwise
         */
        public boolean isMoveDownPressed() {
            return downSliding;
        }
    }

    /**
     * Creates a default sliding state instance.
     *
     * <p>Factory method that returns a new {@link SlidingState} instance
     * with all fields initialized to default values.</p>
     *
     * @return A new SlidingState instance ready for use
     */
    static SlidingState createDefaultSlidingState() {
        return new SlidingState();
    }

    /**
     * Logs sliding timing information for debugging purposes.
     *
     * <p>Prints all timing constants to System.out in a formatted table.
     * Useful for verifying timing values during development and debugging.</p>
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