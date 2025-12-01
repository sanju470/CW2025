package com.comp2042;

import com.comp2042.logic.bricks.BrickRotator;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.util.Duration;

import java.util.List;

/**
 * GameController: Handles game logic, falling, user input, and board updates.
 * FIXED: Proper timing sequence for row clearing
 */
public class GameController implements InputEventListener {

    private final SimpleBoard board = new SimpleBoard();
    private final GuiController viewGuiController;

    /** Score system */
    private final Score score = new Score();
    public Score getScore() { return score; }

    // Game state properties
    private final BooleanProperty isPause = new SimpleBooleanProperty(false);
    private final BooleanProperty isGameOver = new SimpleBooleanProperty(false);

    // Game stats properties
    private final IntegerProperty level = new SimpleIntegerProperty(1);
    private final IntegerProperty lines = new SimpleIntegerProperty(0);
    private final IntegerProperty scoreValue = new SimpleIntegerProperty(0);

    // Sliding control
    private int slideDelay = 0;
    private static final int INITIAL_DELAY = 200;
    private static final int REPEAT_INTERVAL = 50;

    // SINGLE falling timeline - no conflicts
    private Timeline fallTimeline;
    private static final int BASE_FALL_SPEED = 1000;

    // Animation state
    private boolean isAnimatingLineClear = false;

    public GameController(GuiController controller) {
        this.viewGuiController = controller;
        viewGuiController.setEventListener(this);

        board.newGame();

        // Use visible board matrix for rendering
        viewGuiController.initGameView(
                board.getVisibleBoardMatrix(),
                board.getViewData(),
                board.getNextBrickViewData()
        );

        viewGuiController.bindScore(scoreValue);
        viewGuiController.bindLevel(level);
        viewGuiController.bindLines(lines);

        initFallingTimeline();

        System.out.println("=== GAME CONTROLLER INITIALIZED ===");
        debugBoardState();
    }

    public void startGame() {
        System.out.println("=== STARTING NEW GAME ===");

        level.set(1);
        lines.set(0);
        scoreValue.set(0);
        score.reset();
        isPause.set(false);
        isGameOver.set(false);
        isAnimatingLineClear = false;
        board.newGame();
        updateFallSpeed();

        viewGuiController.initGameView(
                board.getVisibleBoardMatrix(),
                board.getViewData(),
                board.getNextBrickViewData()
        );

        System.out.println("=== GAME STARTED ===");
        debugBoardState();
    }

    public void togglePause() {
        if (isGameOver.get()) return;
        isPause.set(!isPause.get());
        if (isPause.get()) {
            if (fallTimeline != null) fallTimeline.pause();
            System.out.println("=== GAME PAUSED ===");
        } else {
            if (fallTimeline != null && !isAnimatingLineClear) fallTimeline.play();
            System.out.println("=== GAME RESUMED ===");
        }
    }

    public void resumeGame() {
        if (!isGameOver.get()) togglePause();
    }

    public void gameOver() {
        System.out.println("=== GAME OVER ===");
        isGameOver.set(true);
        if (fallTimeline != null) fallTimeline.stop();
    }

    public void newGame() {
        startGame();
    }

    public boolean isPaused() {
        return isPause.get();
    }

    public boolean isGameOver() {
        return isGameOver.get();
    }

    private void activatePowerUp() {
        viewGuiController.showPowerUpActivated();
        score.addBonus(50);
        scoreValue.set(score.getScore());
    }

    private void initFallingTimeline() {
        fallTimeline = new Timeline(new KeyFrame(
                Duration.millis(BASE_FALL_SPEED),
                e -> {
                    if (!isPause.get() && !isGameOver.get() && !isAnimatingLineClear) {
                        handleAutoFall();
                    }
                }
        ));
        fallTimeline.setCycleCount(Timeline.INDEFINITE);
        fallTimeline.play();
    }

    private void updateFallSpeed() {
        int currentLevel = level.get();
        int speed = Math.max(100, BASE_FALL_SPEED - (currentLevel - 1) * 50);

        if (fallTimeline != null) {
            fallTimeline.stop();
            fallTimeline.getKeyFrames().clear();
            fallTimeline.getKeyFrames().add(new KeyFrame(
                    Duration.millis(speed),
                    e -> {
                        if (!isPause.get() && !isGameOver.get() && !isAnimatingLineClear) {
                            handleAutoFall();
                        }
                    }
            ));
            if (!isPause.get() && !isGameOver.get() && !isAnimatingLineClear) {
                fallTimeline.play();
            }
        }
    }

    public void updateScore(int newScore) {
        scoreValue.set(newScore);
    }

    public void updateLevel(int newLevel) {
        level.set(newLevel);
        updateFallSpeed();
    }

    /**
     * SIMPLIFIED: Update stats when lines are cleared
     */
    public void onLinesCleared(int cleared) {
        if (cleared <= 0) return;

        System.out.println("Lines cleared: " + cleared);

        // Update lines count
        lines.set(lines.get() + cleared);

        // Update score using the Score class
        score.addLines(cleared);
        int newScore = score.getScore();
        scoreValue.set(newScore);

        // Update level
        int previousLevel = level.get();
        int newLevel = (lines.get() / 10) + 1;
        if (newLevel != previousLevel) {
            level.set(newLevel);
            updateFallSpeed();
            System.out.println("Level up! New level: " + newLevel);
        }
    }

    /**
     * Process line clearing with proper timing sequence
     */
    private ClearRow processLineClearing() {
        // Use the board's built-in clearRows() method
        ClearRow clearRow = board.clearRows();

        if (clearRow == null || clearRow.getLinesRemoved() <= 0) {
            return null;
        }

        System.out.println("Rows cleared: " + clearRow.getLinesRemoved() + ", visual rows: " + clearRow.getClearedRows());

        // Update game stats with the cleared lines
        onLinesCleared(clearRow.getLinesRemoved());

        return clearRow;
    }

    /**
     * Play line clear animation using available GUI methods
     */
    private void playLineClearAnimation(ClearRow clearRow, Runnable onComplete) {
        // Try to use animation if available in GUI controller
        try {
            // Check if GUI controller has animation support
            viewGuiController.getClass().getMethod("playLineClearAnimation", ClearRow.class, Runnable.class)
                    .invoke(viewGuiController, clearRow, onComplete);
            System.out.println("Using GUI controller animation");
        } catch (Exception e) {
            // Fallback: Just execute the callback immediately
            System.out.println("No animation support, executing callback immediately");
            if (onComplete != null) {
                onComplete.run();
            }
        }
    }

    // ============================
    // FIXED: Proper Timing Sequence Methods
    // ============================

    /**
     * Handle auto-fall from timeline (no user input)
     */
    private void handleAutoFall() {
        System.out.println("=== AUTO FALL TRIGGERED ===");
        DownData result = processDownMovement(EventSource.AUTO);
        if (result != null) {
            viewGuiController.handleDownResult(result);
        }
    }

    /**
     * Handle user-initiated down movement
     */
    @Override
    public DownData onDownEvent(MoveEvent event) {
        if (isPause.get() || isGameOver.get() || isAnimatingLineClear) {
            return null;
        }

        System.out.println("=== USER DOWN EVENT ===");
        DownData result = processDownMovement(event.getEventSource());
        if (result != null && event.getEventSource() == EventSource.USER) {
            viewGuiController.handleDownResult(result);
        }
        return result;
    }

    /**
     * FIXED: Proper sequence for down movement and row clearing
     */
    private DownData processDownMovement(EventSource source) {
        if (isPause.get() || isGameOver.get() || isAnimatingLineClear) {
            return null;
        }

        System.out.println("=== PROCESS DOWN MOVEMENT - Source: " + source + " ===");

        // Step 1: Attempt to move brick down
        boolean moved = board.moveBrickDown();
        ClearRow clearRow = null;
        boolean isLocked = false;

        System.out.println("Brick moved down: " + moved);

        if (!moved) {
            // Piece is locked
            isLocked = true;
            System.out.println("BRICK LOCKED - Starting proper sequence");

            // Handle power-ups (if any)
            BrickRotator current = board.getCurrentBrick();
            if (current != null && current.isPowerUp()) {
                activatePowerUp();
            }

            // CRITICAL FIX: Get the CURRENT board state BEFORE any changes
            int[][] boardStateBeforeClear = board.getVisibleBoardMatrix();

            // Process line clearing (this only checks and clears, doesn't spawn new brick)
            clearRow = board.clearRows();

            if (clearRow != null && clearRow.getLinesRemoved() > 0) {
                System.out.println("Rows cleared: " + clearRow.getLinesRemoved());

                // Update game stats
                onLinesCleared(clearRow.getLinesRemoved());

                // Start animation
                isAnimatingLineClear = true;
                if (fallTimeline != null) {
                    fallTimeline.pause();
                }

                // Play animation with callback to continue sequence
                playLineClearAnimation(clearRow, () -> {
                    // After animation, spawn new brick and continue
                    spawnNewBrickAfterClearing();
                });

                // Return early - animation will handle the rest
                return new DownData(
                        clearRow,
                        board.getViewData(),
                        board.getNextBrickViewData(),
                        boardStateBeforeClear, // Use state before clear for animation
                        isLocked
                );
            } else {
                // No rows cleared, spawn new brick immediately
                System.out.println("No rows cleared, spawning new brick");
                spawnNewBrickAfterClearing();
            }

            System.out.println("Post-lock processing complete");
        } else if (source == EventSource.USER) {
            // Award points for user-initiated moves
            score.addSoftDrop(1);
            scoreValue.set(score.getScore());
        }

        // Return data with CURRENT state
        DownData result = new DownData(
                clearRow,
                board.getViewData(),
                board.getNextBrickViewData(),
                board.getVisibleBoardMatrix(), // Current board state
                isLocked
        );

        System.out.println("DownData created - Locked: " + isLocked + ", Has cleared rows: " + (clearRow != null));
        return result;
    }

    /**
     * Helper method to spawn new brick after line clearing
     */
    private void spawnNewBrickAfterClearing() {
        System.out.println("=== SPAWNING NEW BRICK AFTER CLEARING ===");

        // Spawn new brick
        boolean newBrickCreated = board.createNewBrick();

        if (!newBrickCreated) {
            System.out.println("GAME OVER DETECTED - Cannot spawn new brick");
            gameOver();
            viewGuiController.gameOver();
            return;
        }

        // Refresh GUI with new state
        viewGuiController.refreshGameBackground(board.getVisibleBoardMatrix());
        viewGuiController.refreshBrick(board.getViewData());
        viewGuiController.refreshNextPiece(board.getNextBrickViewData());

        // Resume game
        isAnimatingLineClear = false;
        if (!isPause.get() && !isGameOver.get() && fallTimeline != null) {
            fallTimeline.play();
        }

        System.out.println("New brick spawned successfully");
    }

    @Override
    public ViewData onLeftEvent(MoveEvent event) {
        if (isPause.get() || isGameOver.get() || isAnimatingLineClear) {
            return board.getViewData();
        }
        if (board.moveBrickLeft()) {
            ViewData viewData = board.getViewData();
            viewGuiController.refreshBrick(viewData);
            return viewData;
        }
        return board.getViewData();
    }

    @Override
    public ViewData onRightEvent(MoveEvent event) {
        if (isPause.get() || isGameOver.get() || isAnimatingLineClear) {
            return board.getViewData();
        }
        if (board.moveBrickRight()) {
            ViewData viewData = board.getViewData();
            viewGuiController.refreshBrick(viewData);
            return viewData;
        }
        return board.getViewData();
    }

    @Override
    public ViewData onRotateEvent(MoveEvent event) {
        if (isPause.get() || isGameOver.get() || isAnimatingLineClear) {
            return board.getViewData();
        }
        BrickRotator brick = board.getCurrentBrick();
        if (brick != null) {
            boolean rotated = false;
            if (event.getEventType() == EventType.ROTATE_LEFT) {
                rotated = board.rotateLeftBrick();
            } else {
                rotated = board.rotateRightBrick();
            }

            if (rotated) {
                ViewData viewData = board.getViewData();
                viewGuiController.refreshBrick(viewData);
                return viewData;
            }
        }
        return board.getViewData();
    }

    @Override
    public void createNewGame() {
        startGame();
    }

    @Override
    public ViewData spawnNextPiece() {
        if (isGameOver.get()) {
            return null;
        }

        System.out.println("=== MANUAL SPAWN NEXT PIECE ===");
        boolean created = board.createNewBrick();
        if (!created) {
            gameOver();
            viewGuiController.gameOver();
            return null;
        }
        ViewData newBrick = board.getViewData();
        viewGuiController.refreshBrick(newBrick);
        viewGuiController.refreshNextPiece(board.getNextBrickViewData());
        return newBrick;
    }

    public void handleSliding(boolean moveLeftPressed, boolean moveRightPressed) {
        if (isPause.get() || isGameOver.get() || isAnimatingLineClear) return;

        slideDelay += 100;
        if (moveLeftPressed && slideDelay >= INITIAL_DELAY) {
            if (board.moveBrickLeft()) {
                ViewData viewData = board.getViewData();
                viewGuiController.refreshBrick(viewData);
            }
            slideDelay = INITIAL_DELAY - REPEAT_INTERVAL;
        }
        if (moveRightPressed && slideDelay >= INITIAL_DELAY) {
            if (board.moveBrickRight()) {
                ViewData viewData = board.getViewData();
                viewGuiController.refreshBrick(viewData);
            }
            slideDelay = INITIAL_DELAY - REPEAT_INTERVAL;
        }
        if (!moveLeftPressed && !moveRightPressed) {
            slideDelay = 0;
        }
    }

    @Override
    public void handleKeyPressed(javafx.scene.input.KeyEvent e, boolean isPause, boolean isGameOver, GuiController guiController) {
        if (isPause || isGameOver || isAnimatingLineClear) return;

        switch (e.getCode()) {
            case LEFT:
                onLeftEvent(new MoveEvent(EventType.LEFT, EventSource.USER));
                break;
            case RIGHT:
                onRightEvent(new MoveEvent(EventType.RIGHT, EventSource.USER));
                break;
            case DOWN:
                onDownEvent(new MoveEvent(EventType.DOWN, EventSource.USER));
                break;
            case UP:
            case X:
                onRotateEvent(new MoveEvent(EventType.ROTATE_RIGHT, EventSource.USER));
                break;
            case Z:
                onRotateEvent(new MoveEvent(EventType.ROTATE_LEFT, EventSource.USER));
                break;
            case P:
                togglePause();
                break;
            case SPACE:
                hardDrop();
                break;
        }
    }

    @Override
    public void handleKeyReleased(javafx.scene.input.KeyEvent e, SlidingState slidingState) {
        switch (e.getCode()) {
            case LEFT:
                slidingState.setMoveLeftPressed(false);
                break;
            case RIGHT:
                slidingState.setMoveRightPressed(false);
                break;
        }
    }

    @Override
    public void handleSlidingMovement(SlidingState slidingState, boolean isPause, boolean isGameOver, GuiController guiController) {
        if (isPause || isGameOver || isAnimatingLineClear) return;
        handleSliding(slidingState.isMoveLeftPressed(), slidingState.isMoveRightPressed());
    }

    /**
     * Hard drop implementation with proper sequence
     */
    private void hardDrop() {
        if (isPause.get() || isGameOver.get() || isAnimatingLineClear) return;

        System.out.println("=== HARD DROP INITIATED ===");

        int dropDistance = 0;
        int maxSafeDrop = board.getHeight() + SimpleBoard.HIDDEN_ROWS;

        // Perform the actual drop
        while (dropDistance < maxSafeDrop && board.moveBrickDown()) {
            dropDistance++;
        }

        System.out.println("Hard drop distance: " + dropDistance);

        if (dropDistance > 0) {
            // Award hard drop points
            score.addHardDrop(dropDistance);
            scoreValue.set(score.getScore());

            // Process the drop result - brick is now locked
            // Get the state before any changes
            int[][] boardStateBefore = board.getVisibleBoardMatrix();

            // Check for line clearing
            ClearRow clearRow = board.clearRows();
            boolean isLocked = true;

            if (clearRow != null && clearRow.getLinesRemoved() > 0) {
                System.out.println("Hard drop cleared rows: " + clearRow.getLinesRemoved());

                // Update stats
                onLinesCleared(clearRow.getLinesRemoved());

                // Start animation
                isAnimatingLineClear = true;
                if (fallTimeline != null) {
                    fallTimeline.pause();
                }

                // Play animation
                playLineClearAnimation(clearRow, () -> {
                    // After animation, spawn new brick
                    spawnNewBrickAfterClearing();
                });

                // Return early for animation
                DownData result = new DownData(
                        clearRow,
                        board.getViewData(),
                        board.getNextBrickViewData(),
                        boardStateBefore, // Use state before clear
                        isLocked
                );
                viewGuiController.handleDownResult(result);
                return;
            } else {
                // No rows cleared, spawn new brick immediately
                spawnNewBrickAfterClearing();
            }

            System.out.println("=== HARD DROP COMPLETED ===");
        }
    }

    /**
     * Enhanced debug method to check current board state
     */
    public void debugBoardState() {
        System.out.println("=== GAME CONTROLLER BOARD STATE ===");
        System.out.println("Game State - Paused: " + isPause.get() + ", Game Over: " + isGameOver.get() + ", Animating: " + isAnimatingLineClear);
        System.out.println("Stats - Level: " + level.get() + ", Lines: " + lines.get() + ", Score: " + scoreValue.get());

        int[][] visibleMatrix = board.getVisibleBoardMatrix();
        if (visibleMatrix != null) {
            System.out.println("Visible Matrix: " + visibleMatrix.length + "x" +
                    (visibleMatrix.length > 0 ? visibleMatrix[0].length : 0));

            // Count filled cells for debugging
            int filledCells = 0;
            for (int r = 0; r < visibleMatrix.length; r++) {
                int rowFilled = 0;
                for (int c = 0; c < visibleMatrix[r].length; c++) {
                    if (visibleMatrix[r][c] != 0) {
                        filledCells++;
                        rowFilled++;
                    }
                }
                if (rowFilled > 0) {
                    System.out.println("Row " + r + " has " + rowFilled + " filled cells");
                }
            }
            System.out.println("Total filled cells in visible matrix: " + filledCells);
        } else {
            System.out.println("ERROR: Visible matrix is NULL");
        }

        System.out.println("=== END BOARD STATE ===");
    }

    /**
     * Enhanced debug method to verify panel clearing
     */
    public void verifyPanelStates() {
        Platform.runLater(() -> {
            System.out.println("=== PANEL STATE VERIFICATION ===");
            debugBoardState();
        });
    }

    /**
     * Force refresh the entire game view - useful for debugging color issues
     */
    public void forceRefreshGameView() {
        Platform.runLater(() -> {
            System.out.println("=== FORCING GAME VIEW REFRESH ===");
            viewGuiController.refreshGameBackground(board.getVisibleBoardMatrix());
            viewGuiController.refreshBrick(board.getViewData());
            viewGuiController.refreshNextPiece(board.getNextBrickViewData());
            debugBoardState();
        });
    }

    public BooleanProperty isPauseProperty() { return isPause; }
    public BooleanProperty isGameOverProperty() { return isGameOver; }
    public IntegerProperty levelProperty() { return level; }
    public IntegerProperty linesProperty() { return lines; }
    public IntegerProperty scoreProperty() { return scoreValue; }

    /**
     * Check if currently animating line clear
     */
    public boolean isAnimatingLineClear() {
        return isAnimatingLineClear;
    }
}