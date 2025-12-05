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
 * Main game controller that orchestrates all Tetris game logic.
 * Handles game state, player input, scoring, level progression, and boss battles.
 * Implements the InputEventListener interface for user input handling.
 */
public class GameController implements InputEventListener {

    private final SimpleBoard board = new SimpleBoard();
    private final GuiController viewGuiController;
    private final Score score = new Score();

    // Game state properties (observable for UI binding)
    private final BooleanProperty isPause = new SimpleBooleanProperty(false);
    private final BooleanProperty isGameOver = new SimpleBooleanProperty(false);
    private final BooleanProperty isGameWon = new SimpleBooleanProperty(false);

    private final IntegerProperty level = new SimpleIntegerProperty(1);
    private final IntegerProperty lines = new SimpleIntegerProperty(0);
    private final IntegerProperty scoreValue = new SimpleIntegerProperty(0);

    private int linesClearedTotal = 0;
    private final int[] linesNeeded = {0, 10, 25};
    private int bossLinesToDefeat = 10;
    private int bossLinesCleared = 0;
    private Timeline bossAttack;
    private boolean isBossMode = false;
    private final Random random = new Random();

    // Input handling for sliding movement
    private int slideDelay = 0;
    private static final int INITIAL_DELAY = 200;
    private static final int REPEAT_INTERVAL = 50;

    // Game timing
    private Timeline fallTimeline;
    private static final int BASE_FALL_SPEED_LEVEL_1 = 500;
    private static final int BASE_FALL_SPEED_LEVEL_2 = 350;
    private static final int BASE_FALL_SPEED_LEVEL_3 = 200;

    private boolean isAnimatingLineClear = false;

    /**
     * Gets the score object.
     *
     * @return The Score object for the current game
     */
    public Score getScore() { return score; }

    /**
     * Constructs a GameController with the specified GUI controller.
     * Initializes game state, sets up event listeners, and starts the game.
     *
     * @param controller The GUI controller for rendering and user interaction
     */
    public GameController(GuiController controller) {
        this.viewGuiController = controller;
        viewGuiController.setEventListener(this);

        viewGuiController.setGameController(this);

        board.newGame();

        viewGuiController.initGameView(
                board.getVisibleBoardMatrix(),
                board.getViewData(),
                board.getNextBrickViewData()
        );

        // Bind observable properties to GUI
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

    /**
     * Starts a new game with initial state.
     * Resets all scores, levels, and game state flags.
     */
    public void startGame() {
        System.out.println("=== STARTING NEW GAME ===");

        level.set(1);
        lines.set(0);
        linesClearedTotal = 0;
        bossLinesCleared = 0;
        scoreValue.set(0);
        score.reset();
        isPause.set(false);
        isGameOver.set(false);
        isGameWon.set(false);
        isAnimatingLineClear = false;
        isBossMode = false;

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

    /**
     * Toggles the pause state of the game.
     * Pauses/resumes game timers and animations.
     */
    public void togglePause() {
        if (isGameOver.get() || isGameWon.get()) return;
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

    /**
     * Handles pause key press event.
     * Only works if game is not over or won.
     */
    public void handlePauseKey() {
        if (isGameOver.get() || isGameWon.get()) return;
        togglePause();
    }

    /**
     * Handles new game key press event.
     * Starts a fresh game regardless of current state.
     */
    public void handleNewGameKey() {
        startGame();
    }

    /**
     * Resumes a paused game.
     * Does nothing if game is over or won.
     */
    public void resumeGame() {
        if (!isGameOver.get() && !isGameWon.get()) togglePause();
    }

    /**
     * Quits the game application.
     * Cleans up resources and exits.
     */
    public void quitGame() {
        cleanup();
        SoundManager.stopBackgroundMusic();
        System.exit(0);
    }

    /**
     * Ends the game in a loss state.
     * Stops all timers and sets game over flag.
     */
    public void gameOver() {
        System.out.println("=== GAME OVER ===");
        isGameOver.set(true);
        if (fallTimeline != null) fallTimeline.stop();
        if (bossAttack != null) bossAttack.stop();
    }

    /**
     * Ends the game in a victory state.
     * Stops all timers, plays victory sequence, and shows win panel.
     */
    public void gameWon() {
        System.out.println("=== VICTORY! BOSS DEFEATED! ===");
        isGameWon.set(true);

        if (fallTimeline != null) fallTimeline.stop();
        if (bossAttack != null) bossAttack.stop();

        playVictorySound();

        displayYouWinPanel();

        disableGameControls();
    }

    /**
     * Plays the victory sound sequence on the JavaFX application thread.
     */
    private void playVictorySound() {
        Platform.runLater(() -> {
            SoundManager.playVictorySequence();
        });
    }

    /**
     * Displays the victory panel on the JavaFX application thread.
     */
    private void displayYouWinPanel() {
        Platform.runLater(() -> {
            viewGuiController.showVictoryPanel();
            System.out.println("Displaying YOU WIN panel");
        });
    }

    /**
     * Disables game controls after victory.
     */
    private void disableGameControls() {
        System.out.println("Game controls disabled - VICTORY!");
    }

    /**
     * Cleans up game resources (timers, sounds).
     */
    public void cleanup() {
        if (fallTimeline != null) {
            fallTimeline.stop();
        }
        if (bossAttack != null) {
            bossAttack.stop();
        }
        SoundManager.cleanup();
    }

    /**
     * Starts a new game (alias for startGame).
     */
    public void newGame() {
        startGame();
    }

    /**
     * Checks if game is paused.
     *
     * @return true if game is paused, false otherwise
     */
    public boolean isPaused() {
        return isPause.get();
    }

    /**
     * Checks if game is over (loss).
     *
     * @return true if game is over, false otherwise
     */
    public boolean isGameOver() {
        return isGameOver.get();
    }

    /**
     * Checks if game is won (victory).
     *
     * @return true if game is won, false otherwise
     */
    public boolean isGameWon() {
        return isGameWon.get();
    }

    /**
     * Activates a power-up effect and updates score.
     */
    private void activatePowerUp() {
        viewGuiController.showPowerUpActivated();
        score.addBonus(50);
        scoreValue.set(score.getScore());
    }

    /**
     * Initializes the automatic brick falling timeline.
     */
    private void initFallingTimeline() {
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

    /**
     * Updates the falling speed based on current level.
     */
    private void updateFallSpeed() {
        int currentLevel = level.get();
        int speed;

        switch (currentLevel) {
            case 1:
                speed = BASE_FALL_SPEED_LEVEL_1;
                break;
            case 2:
                speed = BASE_FALL_SPEED_LEVEL_2;
                break;
            case 3:
                speed = BASE_FALL_SPEED_LEVEL_3;
                break;
            default:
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

    /**
     * Updates the displayed score value.
     *
     * @param newScore The new score value to display
     */
    public void updateScore(int newScore) {
        scoreValue.set(newScore);
    }

    /**
     * Updates the displayed level and adjusts game speed.
     *
     * @param newLevel The new level value to display
     */
    public void updateLevel(int newLevel) {
        level.set(newLevel);
        updateFallSpeed();
    }

    /**
     * Handles lines being cleared (updates stats and triggers level progression).
     *
     * @param cleared Number of lines cleared
     */
    public void onLinesCleared(int cleared) {
        if (cleared <= 0) return;

        System.out.println("Lines cleared: " + cleared);

        lines.set(lines.get() + cleared);
        linesClearedTotal += cleared;

        if (isBossMode) {
            bossLinesCleared += cleared;
            System.out.println("Boss progress: " + bossLinesCleared + "/" + bossLinesToDefeat + " lines cleared");

            if (bossLinesCleared >= bossLinesToDefeat) {
                gameWon();
                return;
            }
        }

        score.addLines(cleared);
        int newScore = score.getScore();
        scoreValue.set(newScore);

        updateLevel();
    }

    /**
     * Updates level based on total lines cleared.
     * Triggers boss mode when reaching level 3.
     */
    private void updateLevel() {
        if (isBossMode) return;

        int currentLevel = level.get();

        if (currentLevel == 1 && linesClearedTotal >= linesNeeded[1]) {
            level.set(2);
            updateFallSpeed();
            System.out.println("=== LEVEL UP! Now Level 2 (Faster: " + BASE_FALL_SPEED_LEVEL_2 + "ms) ===");
        }
        else if (currentLevel == 2 && linesClearedTotal >= linesNeeded[2]) {
            level.set(3);
            isBossMode = true;
            bossLinesCleared = 0;
            updateFallSpeed();
            startBossMode();
            System.out.println("=== BOSS LEVEL ACTIVATED! Level 3 (Fastest: " + BASE_FALL_SPEED_LEVEL_3 + "ms) ===");
            System.out.println("=== DEFEAT BOSS by clearing " + bossLinesToDefeat + " lines! ===");
        }
    }

    /**
     * Notifies GUI that boss mode has been activated.
     */
    public void notifyBossModeActivation() {
        Platform.runLater(() -> {
            if (viewGuiController != null) {
                try {
                    viewGuiController.getClass().getMethod("setBossLevel", int.class)
                            .invoke(viewGuiController, 3);
                } catch (Exception e) {
                    System.out.println("GUI controller doesn't have setBossLevel method");
                }
            }
        });
    }

    /**
     * Starts boss mode with periodic garbage line attacks.
     */
    private void startBossMode() {
        System.out.println("=== STARTING BOSS MODE ===");

        notifyBossModeActivation();

        bossAttack = new Timeline(new KeyFrame(
                Duration.seconds(10),
                e -> {
                    if (isPause.get() || isGameOver.get() || isGameWon.get() || isAnimatingLineClear) {
                        System.out.println("Boss attack skipped (paused/gameover/victory/animating).");
                        return;
                    }

                    System.out.println("=== BOSS ATTACK: Adding garbage line ===");

                    Platform.runLater(() -> {
                        try {
                            board.addGarbageLine();

                            viewGuiController.refreshGameBackground(board.getVisibleBoardMatrix());
                            viewGuiController.refreshBrick(board.getViewData());
                        } catch (Exception ex) {
                            System.err.println("Error during boss attack: " + ex);
                        }
                    });
                }
        ));
        bossAttack.setCycleCount(Timeline.INDEFINITE);
        bossAttack.play();
    }

    /**
     * Processes line clearing on the board and returns result.
     *
     * @return ClearRow object with clearing information, or null if no lines cleared
     */
    private ClearRow processLineClearing() {
        ClearRow clearRow = board.clearRows();

        if (clearRow == null || clearRow.getLinesRemoved() <= 0) {
            return null;
        }

        System.out.println("Rows cleared: " + clearRow.getLinesRemoved() + ", visual rows: " + clearRow.getClearedRows());

        onLinesCleared(clearRow.getLinesRemoved());

        return clearRow;
    }

    /**
     * Plays line clear animation using GUI controller.
     *
     * @param clearRow ClearRow object with animation data
     * @param onComplete Callback executed after animation completes
     */
    private void playLineClearAnimation(ClearRow clearRow, Runnable onComplete) {
        try {
            viewGuiController.getClass().getMethod("playLineClearAnimation", ClearRow.class, Runnable.class)
                    .invoke(viewGuiController, clearRow, onComplete);
            System.out.println("Using GUI controller animation");
        } catch (Exception e) {
            System.out.println("No animation support, executing callback immediately");
            if (onComplete != null) {
                onComplete.run();
            }
        }
    }

    /**
     * Handles automatic brick falling (game timer event).
     */
    private void handleAutoFall() {
        System.out.println("=== AUTO FALL TRIGGERED ===");
        DownData result = processDownMovement(EventSource.AUTO);
        if (result != null) {
            viewGuiController.handleDownResult(result);
        }
    }

    /**
     * Handles user down arrow key event.
     *
     * @param event The move event containing source information
     * @return DownData with game state update, or null if event ignored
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
     * Processes downward movement logic for both user and automatic events.
     *
     * @param source Source of the movement event (USER, AUTO, or THREAD)
     * @return DownData with updated game state, or null if processing skipped
     */
    private DownData processDownMovement(EventSource source) {
        if (isPause.get() || isGameOver.get() || isGameWon.get() || isAnimatingLineClear) {
            return null;
        }

        System.out.println("=== PROCESS DOWN MOVEMENT - Source: " + source + " ===");

        boolean moved = board.moveBrickDown();
        ClearRow clearRow = null;
        boolean isLocked = false;

        System.out.println("Brick moved down: " + moved);

        if (!moved) {
            isLocked = true;
            System.out.println("BRICK LOCKED - Starting proper sequence");

            BrickRotator current = board.getCurrentBrick();
            if (current != null && current.isPowerUp()) {
                activatePowerUp();
            }

            int[][] boardStateBeforeClear = board.getVisibleBoardMatrix();

            clearRow = board.clearRows();

            if (clearRow != null && clearRow.getLinesRemoved() > 0) {
                System.out.println("Rows cleared: " + clearRow.getLinesRemoved());

                onLinesCleared(clearRow.getLinesRemoved());

                if (isGameWon.get()) {
                    return null;
                }

                isAnimatingLineClear = true;
                if (fallTimeline != null) {
                    fallTimeline.pause();
                }

                if (isBossMode && bossAttack != null) {
                    bossAttack.pause();
                }

                playLineClearAnimation(clearRow, () -> {
                    spawnNewBrickAfterClearing();
                });

                return new DownData(
                        clearRow,
                        board.getViewData(),
                        board.getNextBrickViewData(),
                        boardStateBeforeClear,
                        isLocked
                );
            } else {
                System.out.println("No rows cleared, spawning new brick");
                spawnNewBrickAfterClearing();
            }

            System.out.println("Post-lock processing complete");
        } else if (source == EventSource.USER) {
            score.addSoftDrop(1);
            scoreValue.set(score.getScore());
        }

        DownData result = new DownData(
                clearRow,
                board.getViewData(),
                board.getNextBrickViewData(),
                board.getVisibleBoardMatrix(),
                isLocked
        );

        System.out.println("DownData created - Locked: " + isLocked + ", Has cleared rows: " + (clearRow != null));
        return result;
    }

    /**
     * Spawns a new brick after line clearing animation completes.
     * Handles game over condition if no space for new brick.
     */
    private void spawnNewBrickAfterClearing() {
        System.out.println("=== SPAWNING NEW BRICK AFTER CLEARING ===");

        boolean newBrickCreated = board.createNewBrick();

        if (!newBrickCreated) {
            System.out.println("GAME OVER DETECTED - Cannot spawn new brick");
            gameOver();
            viewGuiController.gameOver();
            return;
        }

        viewGuiController.refreshGameBackground(board.getVisibleBoardMatrix());
        viewGuiController.refreshBrick(board.getViewData());
        viewGuiController.refreshNextPiece(board.getNextBrickViewData());

        isAnimatingLineClear = false;
        if (!isPause.get() && !isGameOver.get() && !isGameWon.get()) {
            if (fallTimeline != null) {
                fallTimeline.play();
            }
            if (isBossMode && bossAttack != null) {
                bossAttack.play();
            }
        }

        System.out.println("New brick spawned successfully");
    }

    /**
     * Handles left arrow key event.
     *
     * @param event The move event
     * @return Updated ViewData for the moved brick
     */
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

    /**
     * Handles right arrow key event.
     *
     * @param event The move event
     * @return Updated ViewData for the moved brick
     */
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

    /**
     * Handles rotation key events (clockwise or counter-clockwise).
     *
     * @param event The move event containing rotation direction
     * @return Updated ViewData for the rotated brick
     */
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

    /**
     * Creates a new game (interface implementation).
     */
    @Override
    public void createNewGame() {
        startGame();
    }

    /**
     * Spawns the next piece manually (for testing or special events).
     *
     * @return ViewData for the new brick, or null if game over
     */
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

    /**
     * Handles sliding movement for left/right arrow keys (continuous movement).
     *
     * @param moveLeftPressed Whether left arrow is held
     * @param moveRightPressed Whether right arrow is held
     */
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

    /**
     * Handles key pressed events from JavaFX input system.
     *
     * @param e The JavaFX key event
     * @param isPause Whether game is currently paused
     * @param isGameOver Whether game is over
     * @param guiController The GUI controller reference
     */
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
            case N:
                handleNewGameKey();
                break;
            case SPACE:
                hardDrop();
                break;
        }
    }

    /**
     * Handles key released events from JavaFX input system.
     * Updates sliding state for continuous movement.
     *
     * @param e The JavaFX key event
     * @param slidingState Current sliding movement state
     */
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

    /**
     * Handles continuous sliding movement based on current sliding state.
     *
     * @param slidingState Current sliding movement state
     * @param isPause Whether game is paused
     * @param isGameOver Whether game is over
     * @param guiController The GUI controller reference
     */
    @Override
    public void handleSlidingMovement(SlidingState slidingState, boolean isPause, boolean isGameOver, GuiController guiController) {
        if (isPause || isGameOver || isAnimatingLineClear) return;
        handleSliding(slidingState.isMoveLeftPressed(), slidingState.isMoveRightPressed());
    }

    /**
     * Performs hard drop (instant drop to bottom) with scoring.
     */
    private void hardDrop() {
        if (isPause.get() || isGameOver.get() || isGameWon.get() || isAnimatingLineClear) return;

        System.out.println("=== HARD DROP INITIATED ===");

        int dropDistance = 0;
        int maxSafeDrop = board.getHeight() + SimpleBoard.HIDDEN_ROWS;

        while (dropDistance < maxSafeDrop && board.moveBrickDown()) {
            dropDistance++;
        }

        System.out.println("Hard drop distance: " + dropDistance);

        if (dropDistance > 0) {
            score.addHardDrop(dropDistance);
            scoreValue.set(score.getScore());

            int[][] boardStateBefore = board.getVisibleBoardMatrix();

            ClearRow clearRow = board.clearRows();
            boolean isLocked = true;

            if (clearRow != null && clearRow.getLinesRemoved() > 0) {
                System.out.println("Hard drop cleared rows: " + clearRow.getLinesRemoved());

                onLinesCleared(clearRow.getLinesRemoved());

                if (isGameWon.get()) {
                    return;
                }

                isAnimatingLineClear = true;
                if (fallTimeline != null) {
                    fallTimeline.pause();
                }

                if (isBossMode && bossAttack != null) {
                    bossAttack.pause();
                }

                playLineClearAnimation(clearRow, () -> {
                    spawnNewBrickAfterClearing();
                });

                DownData result = new DownData(
                        clearRow,
                        board.getViewData(),
                        board.getNextBrickViewData(),
                        boardStateBefore,
                        isLocked
                );
                viewGuiController.handleDownResult(result);
                return;
            } else {
                spawnNewBrickAfterClearing();
            }

            System.out.println("=== HARD DROP COMPLETED ===");
        }
    }

    /**
     * Prints debug information about current game state to console.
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
     * Verifies panel states on the JavaFX application thread.
     */
    public void verifyPanelStates() {
        Platform.runLater(() -> {
            System.out.println("=== PANEL STATE VERIFICATION ===");
            debugBoardState();
        });
    }

    /**
     * Forces a complete refresh of the game view on the JavaFX application thread.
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

    // Observable property getters for UI binding

    /**
     * Gets the pause state property.
     *
     * @return BooleanProperty for pause state
     */
    public BooleanProperty isPauseProperty() { return isPause; }

    /**
     * Gets the game over state property.
     *
     * @return BooleanProperty for game over state
     */
    public BooleanProperty isGameOverProperty() { return isGameOver; }

    /**
     * Gets the game won state property.
     *
     * @return BooleanProperty for game won state
     */
    public BooleanProperty isGameWonProperty() { return isGameWon; }

    /**
     * Gets the level property.
     *
     * @return IntegerProperty for current level
     */
    public IntegerProperty levelProperty() { return level; }

    /**
     * Gets the lines cleared property.
     *
     * @return IntegerProperty for lines cleared count
     */
    public IntegerProperty linesProperty() { return lines; }

    /**
     * Gets the score property.
     *
     * @return IntegerProperty for current score
     */
    public IntegerProperty scoreProperty() { return scoreValue; }

    /**
     * Checks if line clear animation is currently playing.
     *
     * @return true if animating line clear, false otherwise
     */
    public boolean isAnimatingLineClear() {
        return isAnimatingLineClear;
    }

    /**
     * Checks if boss mode is active.
     *
     * @return true if boss mode is active, false otherwise
     */
    public boolean isBossMode() {
        return isBossMode;
    }

    /**
     * Gets total lines cleared in current game.
     *
     * @return Total number of lines cleared
     */
    public int getTotalLinesCleared() {
        return linesClearedTotal;
    }

    /**
     * Gets current falling speed based on level.
     *
     * @return Fall speed in milliseconds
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
     * Gets lines cleared in boss mode.
     *
     * @return Number of lines cleared during boss mode
     */
    public int getBossLinesCleared() {
        return bossLinesCleared;
    }

    /**
     * Gets total lines needed to defeat boss.
     *
     * @return Lines required to win boss battle
     */
    public int getBossLinesToDefeat() {
        return bossLinesToDefeat;
    }

    /**
     * Calculates boss battle progress percentage.
     *
     * @return Percentage progress (0-100)
     */
    public int getBossProgressPercentage() {
        if (bossLinesToDefeat == 0) return 0;
        return Math.min(100, (bossLinesCleared * 100) / bossLinesToDefeat);
    }
}