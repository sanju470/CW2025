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

        // Ignore game input if paused or game over
        if (isPaused || isGameOver) {
            event.consume();
            return;
        }

        // Handle game input
        switch (code) {
            case LEFT, A -> {
                ViewData result = onLeftEvent(new MoveEvent(EventType.LEFT, EventSource.USER));
                if (guiController != null) guiController.refreshBrick(result);
            }
            case RIGHT, D -> {
                ViewData result = onRightEvent(new MoveEvent(EventType.RIGHT, EventSource.USER));
                if (guiController != null) guiController.refreshBrick(result);
            }
            case UP, W, SHIFT -> {
                ViewData result = onRotateEvent(new MoveEvent(EventType.ROTATE, EventSource.USER));
                if (guiController != null) guiController.refreshBrick(result);
            }
            case DOWN, S -> {
                DownData result = onDownEvent(new MoveEvent(EventType.DOWN, EventSource.USER));
                if (result != null && guiController != null) {
                    guiController.handleDownResult(result);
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
                if (guiController != null) guiController.refreshBrick(result);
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
            case LEFT, A -> slidingState.setMoveLeftPressed(false);
            case RIGHT, D -> slidingState.setMoveRightPressed(false);
        }
    }

    /**
     * Handles sliding movement for continuous key presses
     *
     * @param slidingState Current sliding state
     * @param isPaused Whether the game is paused
     * @param isGameOver Whether the game is over
     * @param guiController Reference to GUI controller
     */
    default void handleSlidingMovement(SlidingState slidingState, boolean isPaused, boolean isGameOver, GuiController guiController) {
        if (isPaused || isGameOver || slidingState == null) return;

        long now = System.currentTimeMillis();

        // Handle left movement sliding
        if (slidingState.isMoveLeftPressed()) {
            long held = now - slidingState.getLeftPressedAt();
            if (held >= slidingState.getInitialDelay() &&
                    (slidingState.getLastLeftRepeatAt() == 0 ||
                            now - slidingState.getLastLeftRepeatAt() >= slidingState.getRepeatInterval())) {
                slidingState.setLastLeftRepeatAt(now);
                ViewData result = onLeftEvent(new MoveEvent(EventType.LEFT, EventSource.USER));
                if (guiController != null) guiController.refreshBrick(result);
            }
        }

        // Handle right movement sliding
        if (slidingState.isMoveRightPressed()) {
            long held = now - slidingState.getRightPressedAt();
            if (held >= slidingState.getInitialDelay() &&
                    (slidingState.getLastRightRepeatAt() == 0 ||
                            now - slidingState.getLastRightRepeatAt() >= slidingState.getRepeatInterval())) {
                slidingState.setLastRightRepeatAt(now);
                ViewData result = onRightEvent(new MoveEvent(EventType.RIGHT, EventSource.USER));
                if (guiController != null) guiController.refreshBrick(result);
            }
        }
    }

    /**
     * Handles hard drop - moves piece down until it locks
     */
    private void handleHardDrop(GuiController guiController) {
        if (guiController == null) return;

        boolean moved;
        do {
            DownData result = onDownEvent(new MoveEvent(EventType.DOWN, EventSource.USER));
            moved = result != null && !result.isLocked();

            if (result != null) {
                guiController.handleDownResult(result);
            }
        } while (moved);
    }

    /**
     * Handles hold piece functionality (to be implemented by concrete classes)
     */
    private void handleHoldPiece(GuiController guiController) {
        // This would be implemented by the concrete class
        // For now, it's a placeholder for hold piece functionality
        if (guiController != null) {
            // Could show a notification that hold is not implemented
        }
    }

    // ============================
    // Sliding State Inner Class
    // ============================

    /**
     * Inner class to manage sliding movement state
     */
    class SlidingState {
        private boolean moveLeftPressed = false;
        private boolean moveRightPressed = false;
        private long leftPressedAt = 0;
        private long rightPressedAt = 0;
        private long lastLeftRepeatAt = 0;
        private long lastRightRepeatAt = 0;
        private final long initialDelay;
        private final long repeatInterval;

        public SlidingState(long initialDelay, long repeatInterval) {
            this.initialDelay = initialDelay;
            this.repeatInterval = repeatInterval;
        }

        public SlidingState() {
            this(150, 80); // Default values
        }

        // Getters and setters
        public boolean isMoveLeftPressed() { return moveLeftPressed; }
        public void setMoveLeftPressed(boolean moveLeftPressed) {
            this.moveLeftPressed = moveLeftPressed;
            if (moveLeftPressed && leftPressedAt == 0) {
                leftPressedAt = System.currentTimeMillis();
                lastLeftRepeatAt = 0;
            } else if (!moveLeftPressed) {
                leftPressedAt = 0;
                lastLeftRepeatAt = 0;
            }
        }

        public boolean isMoveRightPressed() { return moveRightPressed; }
        public void setMoveRightPressed(boolean moveRightPressed) {
            this.moveRightPressed = moveRightPressed;
            if (moveRightPressed && rightPressedAt == 0) {
                rightPressedAt = System.currentTimeMillis();
                lastRightRepeatAt = 0;
            } else if (!moveRightPressed) {
                rightPressedAt = 0;
                lastRightRepeatAt = 0;
            }
        }

        public long getLeftPressedAt() { return leftPressedAt; }
        public long getRightPressedAt() { return rightPressedAt; }
        public long getLastLeftRepeatAt() { return lastLeftRepeatAt; }
        public void setLastLeftRepeatAt(long lastLeftRepeatAt) { this.lastLeftRepeatAt = lastLeftRepeatAt; }
        public long getLastRightRepeatAt() { return lastRightRepeatAt; }
        public void setLastRightRepeatAt(long lastRightRepeatAt) { this.lastRightRepeatAt = lastRightRepeatAt; }
        public long getInitialDelay() { return initialDelay; }
        public long getRepeatInterval() { return repeatInterval; }
    }
}