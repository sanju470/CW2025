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

import java.util.Random;

/**
 * GameController: Handles game logic, falling, user input, and board updates.
 * ADDED: 3-level system with boss mode and victory condition
 * FIXED: Smoother falling speeds
 * FIXED: Boss mode timing and glitches
 * ADDED: Victory sequence with YOU WIN panel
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
    private final BooleanProperty isGameWon = new SimpleBooleanProperty(false); // NEW: Victory state

    // Game stats properties
    private final IntegerProperty level = new SimpleIntegerProperty(1);
    private final IntegerProperty lines = new SimpleIntegerProperty(0);
    private final IntegerProperty scoreValue = new SimpleIntegerProperty(0);

    // ==================== NEW: Level System Variables ====================
    private int linesClearedTotal = 0;
    // Use explicit cumulative thresholds for clarity:
    // index 0 unused, index 1 = lines required to reach Level 2 (10 total),
    // index 2 = lines required to reach Level 3 (25 total)
    private final int[] linesNeeded = {0, 10, 25};

    // NEW: Boss defeat conditions
    private int bossLinesToDefeat = 10; // Need to clear 10 lines in boss mode to win
    private int bossLinesCleared = 0;   // Lines cleared during boss mode

    private Timeline bossAttack; // Boss mode garbage line timeline
    private boolean isBossMode = false;
    private final Random random = new Random();
    // ====================================================================

    // Sliding control
    private int slideDelay = 0;
    private static final int INITIAL_DELAY = 200;
    private static final int REPEAT_INTERVAL = 50;

    // SINGLE falling timeline - no conflicts
    private Timeline fallTimeline;

    // FIXED: Smoother falling speeds - Tetris standard speeds
    private static final int BASE_FALL_SPEED_LEVEL_1 = 500;  // Faster: 500ms per drop (was 1000ms)
    private static final int BASE_FALL_SPEED_LEVEL_2 = 350;  // Faster: 350ms per drop (was 650ms)
    private static final int BASE_FALL_SPEED_LEVEL_3 = 200;  // Faster: 200ms per drop (was 400ms)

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
        System.out.println("Level System: " + linesNeeded[1] + " lines → Level 2, " + linesNeeded[2] + " total lines → Level 3 (BOSS)");
        System.out.println("Boss Victory: Clear " + bossLinesToDefeat + " lines in boss mode to win!");
        System.out.println("Level 1 Speed: " + BASE_FALL_SPEED_LEVEL_1 + "ms");
        System.out.println("Level 2 Speed: " + BASE_FALL_SPEED_LEVEL_2 + "ms");
        System.out.println("Level 3 Speed: " + BASE_FALL_SPEED_LEVEL_3 + "ms");
        debugBoardState();
    }

    public void startGame() {
        System.out.println("=== STARTING NEW GAME ===");

        // Reset level system
        level.set(1);
        lines.set(0);
        linesClearedTotal = 0;
        bossLinesCleared = 0; // NEW: Reset boss progress
        scoreValue.set(0);
        score.reset();
        isPause.set(false);
        isGameOver.set(false);
        isGameWon.set(false); // NEW: Reset victory state
        isAnimatingLineClear = false;
        isBossMode = false;

        // Stop any boss attacks
        if (bossAttack != null) {
            bossAttack.stop();
            bossAttack = null;
        }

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
        if (isGameOver.get() || isGameWon.get()) return; // NEW: Don't pause if game is won
        isPause.set(!isPause.get());
        if (isPause.get()) {
            if (fallTimeline != null) fallTimeline.pause();
            if (isBossMode && bossAttack != null) bossAttack.pause();
            System.out.println("=== GAME PAUSED ===");
        } else {
            if (fallTimeline != null && !isAnimatingLineClear) fallTimeline.play();
            if (isBossMode && bossAttack != null) bossAttack.play();
            System.out.println("=== GAME RESUMED ===");
        }
    }

    public void resumeGame() {
        if (!isGameOver.get() && !isGameWon.get()) togglePause(); // NEW: Check victory state
    }

    public void gameOver() {
        System.out.println("=== GAME OVER ===");
        isGameOver.set(true);
        if (fallTimeline != null) fallTimeline.stop();
        if (bossAttack != null) bossAttack.stop();
    }

    /**
     * NEW: Victory sequence
     */
    public void gameWon() {
        System.out.println("=== VICTORY! BOSS DEFEATED! ===");
        isGameWon.set(true);

        // Stop all timers
        if (fallTimeline != null) fallTimeline.stop();
        if (bossAttack != null) bossAttack.stop();

        // Play victory sound
        playVictorySound();

        // Display YOU WIN panel
        displayYouWinPanel();

        // Disable game controls
        disableGameControls();
    }

    /**
     * NEW: Play victory sound
     */
    private void playVictorySound() {
        Platform.runLater(() -> {
            // Try to play victory sound through GUI controller
            try {
                viewGuiController.getClass().getMethod("playVictorySound")
                        .invoke(viewGuiController);
                System.out.println("Playing victory sound");
            } catch (Exception e) {
                // Method doesn't exist, just log
                System.out.println("No victory sound method available");
            }
        });
    }

    /**
     * NEW: Display YOU WIN panel
     */
    private void displayYouWinPanel() {
        Platform.runLater(() -> {
            // Try to display victory panel through GUI controller
            try {
                viewGuiController.getClass().getMethod("showVictoryPanel")
                        .invoke(viewGuiController);
                System.out.println("Displaying YOU WIN panel");
            } catch (Exception e) {
                // Method doesn't exist, use alternative or show in console
                System.out.println("=====================================");
                System.out.println("            YOU WIN!");
                System.out.println("   BOSS DEFEATED! CONGRATULATIONS!");
                System.out.println("   Final Score: " + score.getScore());
                System.out.println("   Lines Cleared: " + linesClearedTotal);
                System.out.println("=====================================");
            }
        });
    }

    /**
     * NEW: Disable game controls
     */
    private void disableGameControls() {
        // Game controls are automatically disabled because:
        // 1. isGameWon.set(true) will prevent input handling
        // 2. Timers are stopped
        System.out.println("Game controls disabled - VICTORY!");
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

    // NEW: Check if game is won
    public boolean isGameWon() {
        return isGameWon.get();
    }

    private void activatePowerUp() {
        viewGuiController.showPowerUpActivated();
        score.addBonus(50);
        scoreValue.set(score.getScore());
    }

    private void initFallingTimeline() {
        // Start with Level 1 speed
        fallTimeline = new Timeline(new KeyFrame(
                Duration.millis(BASE_FALL_SPEED_LEVEL_1),
                e -> {
                    if (!isPause.get() && !isGameOver.get() && !isGameWon.get() && !isAnimatingLineClear) {
                        handleAutoFall();
                    }
                }
        ));
        fallTimeline.setCycleCount(Timeline.INDEFINITE);
        fallTimeline.play();
    }

    private void updateFallSpeed() {
        int currentLevel = level.get();
        int speed;

        // Set different speeds for each level - MUCH FASTER NOW
        switch (currentLevel) {
            case 1:
                speed = BASE_FALL_SPEED_LEVEL_1; // Normal - 500ms (was 1000ms)
                break;
            case 2:
                speed = BASE_FALL_SPEED_LEVEL_2; // Faster - 350ms (was 650ms)
                break;
            case 3:
                speed = BASE_FALL_SPEED_LEVEL_3; // Fastest (Boss level) - 200ms (was 400ms)
                break;
            default:
                // Progressive speed increase for levels beyond 3
                speed = Math.max(50, BASE_FALL_SPEED_LEVEL_3 - (currentLevel - 3) * 30);
        }

        System.out.println("Updating fall speed to: " + speed + "ms for Level " + currentLevel);

        if (fallTimeline != null) {
            fallTimeline.stop();
            fallTimeline.getKeyFrames().clear();
            fallTimeline.getKeyFrames().add(new KeyFrame(
                    Duration.millis(speed),
                    e -> {
                        if (!isPause.get() && !isGameOver.get() && !isGameWon.get() && !isAnimatingLineClear) {
                            handleAutoFall();
                        }
                    }
            ));
            if (!isPause.get() && !isGameOver.get() && !isGameWon.get() && !isAnimatingLineClear) {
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
        linesClearedTotal += cleared;

        // NEW: If in boss mode, track boss defeat progress
        if (isBossMode) {
            bossLinesCleared += cleared;
            System.out.println("Boss progress: " + bossLinesCleared + "/" + bossLinesToDefeat + " lines cleared");

            // Check victory condition
            if (bossLinesCleared >= bossLinesToDefeat) {
                // VICTORY! Boss defeated!
                gameWon();
                return; // Stop further processing
            }
        }

        // Update score using the Score class
        score.addLines(cleared);
        int newScore = score.getScore();
        scoreValue.set(newScore);

        // NEW: Check for level progression (only if not in boss mode)
        updateLevel();
    }

    /**
     * NEW: Update level based on total lines cleared
     */
    private void updateLevel() {
        if (isBossMode) return; // Already in boss level

        int currentLevel = level.get();

        // Level progression rules (cumulative thresholds):
        // Level 1 → Level 2 when total lines >= linesNeeded[1] (10)
        // Level 2 → Level 3 (Boss) when total lines >= linesNeeded[2] (25)
        if (currentLevel == 1 && linesClearedTotal >= linesNeeded[1]) {
            level.set(2);
            updateFallSpeed();
            System.out.println("=== LEVEL UP! Now Level 2 (Faster: " + BASE_FALL_SPEED_LEVEL_2 + "ms) ===");
        }
        else if (currentLevel == 2 && linesClearedTotal >= linesNeeded[2]) {
            level.set(3);
            isBossMode = true;
            bossLinesCleared = 0; // Reset boss progress counter
            updateFallSpeed();
            startBossMode();
            System.out.println("=== BOSS LEVEL ACTIVATED! Level 3 (Fastest: " + BASE_FALL_SPEED_LEVEL_3 + "ms) ===");
            System.out.println("=== DEFEAT BOSS by clearing " + bossLinesToDefeat + " lines! ===");
        }
    }

    /**
     * NEW: Notify GUI controller about boss mode activation
     * This helps synchronize visual effects with game logic
     */
    public void notifyBossModeActivation() {
        Platform.runLater(() -> {
            if (viewGuiController != null) {
                // Try to call setBossLevel if it exists
                try {
                    viewGuiController.getClass().getMethod("setBossLevel", int.class)
                            .invoke(viewGuiController, 3);
                } catch (Exception e) {
                    // Method doesn't exist, use alternative approach
                    System.out.println("GUI controller doesn't have setBossLevel method");
                }
            }
        });
    }

    /**
     * NEW: Start boss mode special effects
     */
    private void startBossMode() {
        System.out.println("=== STARTING BOSS MODE ===");

        // Notify GUI about boss mode
        notifyBossModeActivation();

        // Every 10 seconds, add a garbage line (but skip if animating or paused)
        bossAttack = new Timeline(new KeyFrame(
                Duration.seconds(10),
                e -> {
                    // Do a quick state check first
                    if (isPause.get() || isGameOver.get() || isGameWon.get() || isAnimatingLineClear) {
                        System.out.println("Boss attack skipped (paused/gameover/victory/animating).");
                        return;
                    }

                    System.out.println("=== BOSS ATTACK: Adding garbage line ===");

                    // Ensure board mutation + GUI refresh happen on JavaFX thread
                    Platform.runLater(() -> {
                        try {
                            board.addGarbageLine();

                            // Refresh view safely
                            viewGuiController.refreshGameBackground(board.getVisibleBoardMatrix());
                            viewGuiController.refreshBrick(board.getViewData());
                        } catch (Exception ex) {
                            System.err.println("Error during boss attack: " + ex);
                            // We don't rethrow — just log so boss attack doesn't crash the app
                        }
                    });
                }
        ));
        bossAttack.setCycleCount(Timeline.INDEFINITE);
        bossAttack.play();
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
        if (isPause.get() || isGameOver.get() || isGameWon.get() || isAnimatingLineClear) {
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
        if (isPause.get() || isGameOver.get() || isGameWon.get() || isAnimatingLineClear) {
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

                // Check if victory was achieved
                if (isGameWon.get()) {
                    return null; // Game is won, stop processing
                }

                // Start animation
                isAnimatingLineClear = true;
                if (fallTimeline != null) {
                    fallTimeline.pause();
                }

                // Pause boss attacks during animation
                if (isBossMode && bossAttack != null) {
                    bossAttack.pause();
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
        if (!isPause.get() && !isGameOver.get() && !isGameWon.get()) {
            if (fallTimeline != null) {
                fallTimeline.play();
            }
            // Resume boss attacks if in boss mode
            if (isBossMode && bossAttack != null) {
                bossAttack.play();
            }
        }

        System.out.println("New brick spawned successfully");
    }

    @Override
    public ViewData onLeftEvent(MoveEvent event) {
        if (isPause.get() || isGameOver.get() || isGameWon.get() || isAnimatingLineClear) {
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
        if (isPause.get() || isGameOver.get() || isGameWon.get() || isAnimatingLineClear) {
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
        if (isPause.get() || isGameOver.get() || isGameWon.get() || isAnimatingLineClear) {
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
        if (isGameOver.get() || isGameWon.get()) {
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
        if (isPause.get() || isGameOver.get() || isGameWon.get() || isAnimatingLineClear) return;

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
        if (isPause.get() || isGameOver.get() || isGameWon.get() || isAnimatingLineClear) return;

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

                // Check if victory was achieved
                if (isGameWon.get()) {
                    return; // Game is won, stop processing
                }

                // Start animation
                isAnimatingLineClear = true;
                if (fallTimeline != null) {
                    fallTimeline.pause();
                }

                // Pause boss attacks during animation
                if (isBossMode && bossAttack != null) {
                    bossAttack.pause();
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
        System.out.println("Game State - Paused: " + isPause.get() + ", Game Over: " + isGameOver.get() +
                ", Game Won: " + isGameWon.get() + ", Animating: " + isAnimatingLineClear +
                ", Boss Mode: " + isBossMode);
        System.out.println("Stats - Level: " + level.get() + ", Lines: " + lines.get() +
                ", Total Lines: " + linesClearedTotal + ", Score: " + scoreValue.get());
        if (isBossMode) {
            System.out.println("Boss Progress: " + bossLinesCleared + "/" + bossLinesToDefeat + " lines cleared");
        }
        System.out.println("Level Progress - Lines to Level 2: " + Math.max(0, linesNeeded[1] - linesClearedTotal) +
                ", Lines to Level 3: " + Math.max(0, linesNeeded[2] - linesClearedTotal));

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
    public BooleanProperty isGameWonProperty() { return isGameWon; } // NEW: Victory property
    public IntegerProperty levelProperty() { return level; }
    public IntegerProperty linesProperty() { return lines; }
    public IntegerProperty scoreProperty() { return scoreValue; }

    /**
     * Check if currently animating line clear
     */
    public boolean isAnimatingLineClear() {
        return isAnimatingLineClear;
    }

    /**
     * Get current boss mode status
     */
    public boolean isBossMode() {
        return isBossMode;
    }

    /**
     * Get total lines cleared
     */
    public int getTotalLinesCleared() {
        return linesClearedTotal;
    }

    /**
     * Get current fall speed in milliseconds
     */
    public int getCurrentFallSpeed() {
        int currentLevel = level.get();
        switch (currentLevel) {
            case 1: return BASE_FALL_SPEED_LEVEL_1;
            case 2: return BASE_FALL_SPEED_LEVEL_2;
            case 3: return BASE_FALL_SPEED_LEVEL_3;
            default: return BASE_FALL_SPEED_LEVEL_3;
        }
    }

    /**
     * NEW: Get boss defeat progress
     */
    public int getBossLinesCleared() {
        return bossLinesCleared;
    }

    /**
     * NEW: Get boss lines to defeat
     */
    public int getBossLinesToDefeat() {
        return bossLinesToDefeat;
    }

    /**
     * NEW: Get boss progress percentage (0-100)
     */
    public int getBossProgressPercentage() {
        if (bossLinesToDefeat == 0) return 0;
        return Math.min(100, (bossLinesCleared * 100) / bossLinesToDefeat);
    }
}