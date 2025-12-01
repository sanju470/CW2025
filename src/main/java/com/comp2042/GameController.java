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

/**
 * GameController: Handles game logic, falling, user input, and board updates.
 * FIXED: Coordinate system consistency - always use visible matrix for GUI
 * FIXED: Disappearing pieces issue with proper clearing sequence
 * FIXED: Color synchronization between board and GUI
 * FIXED: Removed all double locking and redundant spawning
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

    public GameController(GuiController controller) {
        this.viewGuiController = controller;
        viewGuiController.setEventListener(this);

        // Test coordinate system on startup
        board.testCoordinateSystem();

        board.newGame();

        // CRITICAL FIX: Use visible board matrix for rendering
        viewGuiController.initGameView(
                board.getVisibleBoardMatrix(), // Use visible matrix, not full matrix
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
        board.newGame();
        updateFallSpeed();

        // CRITICAL FIX: Use visible board matrix for rendering
        viewGuiController.initGameView(
                board.getVisibleBoardMatrix(), // Use visible matrix, not full matrix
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
            if (fallTimeline != null) fallTimeline.play();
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
                    if (!isPause.get() && !isGameOver.get()) {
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
                        if (!isPause.get() && !isGameOver.get()) {
                            handleAutoFall();
                        }
                    }
            ));
            if (!isPause.get() && !isGameOver.get()) {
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

    public void onLinesCleared(int cleared) {
        if (cleared <= 0) return;

        System.out.println("Lines cleared: " + cleared);

        lines.set(lines.get() + cleared);
        int[] pts = {0, 40, 100, 300, 1200};
        int points = pts[Math.min(cleared, 4)] * level.get();
        scoreValue.set(scoreValue.get() + points);

        int newLevel = lines.get() / 10 + 1;
        if (newLevel != level.get()) {
            level.set(newLevel);
            updateFallSpeed();
            System.out.println("Level up! New level: " + newLevel);
        }
        score.addLines(cleared);
    }

    // ============================
    // FIXED: Single Responsibility - Separate Methods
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
        if (isPause.get() || isGameOver.get()) {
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
     * CRITICAL FIX: Single method for down movement logic
     * Handles both auto-fall and user input with proper matrix coordination
     * FIXED: Completely removed double locking and redundant spawning
     */
    private DownData processDownMovement(EventSource source) {
        if (isPause.get() || isGameOver.get()) {
            return null;
        }

        System.out.println("=== PROCESS DOWN MOVEMENT - Source: " + source + " ===");

        // Step 1: Attempt to move brick down
        boolean moved = board.moveBrickDown();
        ClearRow clearRow = null;
        boolean isLocked = false;

        System.out.println("Brick moved down: " + moved);

        if (!moved) {
            // CRITICAL FIX: Piece is already locked by moveBrickDown()
            // SimpleBoard.lockPiece() has already been called and spawnNextBrick() executed
            isLocked = true;
            System.out.println("BRICK LOCKED - Processing post-lock logic");

            // Step 2: Handle power-ups (if any)
            BrickRotator current = board.getCurrentBrick();
            if (current != null && current.isPowerUp()) {
                activatePowerUp();
            }

            // Step 3: Clear any completed rows
            clearRow = board.clearRows();
            if (clearRow != null && clearRow.getClearedRows() != null) {
                int clearedCount = clearRow.getClearedRows().size();
                if (clearedCount > 0) {
                    System.out.println("Rows cleared: " + clearedCount);
                    onLinesCleared(clearedCount);
                }
            }

            // Step 4: Check for game over
            if (board.isGameOver()) {
                System.out.println("GAME OVER DETECTED");
                gameOver();
                viewGuiController.gameOver();
                return null;
            }

            System.out.println("Post-lock processing complete");
        } else if (source == EventSource.USER) {
            // Only award points for user-initiated moves
            scoreValue.set(scoreValue.get() + 1);
            score.add(1);
        }

        // Step 5: Return data with CURRENT state
        // CRITICAL FIX: Always use visible board matrix for rendering
        int[][] visibleMatrix = board.getVisibleBoardMatrix();

        // Enhanced debugging for locked pieces
        if (isLocked) {
            System.out.println("=== POST-LOCK VISIBLE MATRIX ANALYSIS ===");
            int coloredCells = 0;
            for (int r = 0; r < visibleMatrix.length; r++) {
                for (int c = 0; c < visibleMatrix[r].length; c++) {
                    if (visibleMatrix[r][c] != 0) {
                        coloredCells++;
                        if (coloredCells <= 10) { // Limit output
                            System.out.println("Visible cell [" + r + "," + c + "] type: " + visibleMatrix[r][c]);
                        }
                    }
                }
            }
            System.out.println("Total colored cells in visible matrix: " + coloredCells);
            System.out.println("=== END ANALYSIS ===");
        }

        DownData result = new DownData(
                clearRow,
                board.getViewData(),
                board.getNextBrickViewData(),
                visibleMatrix, // Use visible matrix for GUI rendering
                isLocked
        );

        System.out.println("DownData created - Locked: " + isLocked + ", Has cleared rows: " + (clearRow != null));
        return result;
    }

    @Override
    public ViewData onLeftEvent(MoveEvent event) {
        if (isPause.get() || isGameOver.get()) {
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
        if (isPause.get() || isGameOver.get()) {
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
        if (isPause.get() || isGameOver.get()) {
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
        if (isPause.get() || isGameOver.get()) return;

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
        if (isPause || isGameOver) return;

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
        if (isPause || isGameOver) return;
        handleSliding(slidingState.isMoveLeftPressed(), slidingState.isMoveRightPressed());
    }

    /**
     * FIXED: Hard drop with proper boundary checks and safety limits
     * FIXED: Uses unified down processor to avoid bypassing locking logic
     */
    private void hardDrop() {
        if (isPause.get() || isGameOver.get()) return;

        System.out.println("=== HARD DROP INITIATED ===");

        int dropDistance = 0;
        int maxSafeDrop = board.getHeight() + SimpleBoard.HIDDEN_ROWS; // Safety limit

        // Perform the actual drop
        while (dropDistance < maxSafeDrop && board.moveBrickDown()) {
            dropDistance++;
        }

        System.out.println("Hard drop distance: " + dropDistance);

        if (dropDistance > 0) {
            int points = dropDistance * 2;
            scoreValue.set(scoreValue.get() + points);
            score.add(points);

            // CRITICAL FIX: Use the unified down movement processor
            // This ensures proper locking and matrix synchronization
            DownData result = processDownMovement(EventSource.USER);
            if (result != null) {
                viewGuiController.handleDownResult(result);
            }

            System.out.println("=== HARD DROP COMPLETED ===");
        }
    }

    /**
     * Enhanced debug method to check current board state
     * Provides comprehensive information for debugging disappearing pieces
     */
    public void debugBoardState() {
        System.out.println("=== GAME CONTROLLER BOARD STATE ===");
        System.out.println("Game State - Paused: " + isPause.get() + ", Game Over: " + isGameOver.get());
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

            // Print detailed view of first few rows
            System.out.println("Detailed view of first 6 rows:");
            for (int r = 0; r < Math.min(6, visibleMatrix.length); r++) {
                StringBuilder row = new StringBuilder();
                for (int c = 0; c < visibleMatrix[r].length; c++) {
                    row.append(visibleMatrix[r][c] == 0 ? "." : visibleMatrix[r][c]).append(" ");
                }
                System.out.println("Row " + r + ": " + row.toString());
            }
        } else {
            System.out.println("ERROR: Visible matrix is NULL");
        }

        // Check current brick state
        ViewData currentBrick = board.getViewData();
        if (currentBrick != null) {
            System.out.println("Current brick - Position: (" + currentBrick.getX() + ", " + currentBrick.getY() +
                    "), Type: " + currentBrick.getBrickType());
            int[][] brickShape = currentBrick.getShape();
            if (brickShape != null) {
                System.out.println("Current brick shape: " + brickShape.length + "x" +
                        (brickShape.length > 0 ? brickShape[0].length : 0));
            }
        } else {
            System.out.println("Current brick is NULL");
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
}