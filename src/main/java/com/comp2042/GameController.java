package com.comp2042;

import com.comp2042.logic.bricks.BrickRotator;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.util.Duration;

import java.util.Collections;
import java.util.List;

/**
 * GameController: Handles game logic, falling, user input, and board updates.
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

    // -------------------------------
    // Sliding control
    // -------------------------------
    private int slideDelay = 0;
    private static final int INITIAL_DELAY = 200; // ms before repeating movement
    private static final int REPEAT_INTERVAL = 50; // ms repeat interval

    // -------------------------------
    // Falling timeline
    // -------------------------------
    private Timeline fallTimeline;
    private static final int BASE_FALL_SPEED = 1000; // ms

    public GameController(GuiController controller) {
        this.viewGuiController = controller;

        // Link GUI → GameController for events
        viewGuiController.setEventListener(this);

        // Initialize board
        board.newGame();

        // Initialize GUI
        viewGuiController.initGameView(
                board.getBoardMatrix(),
                board.getViewData(),
                board.getNextBrickViewData()
        );

        // Bind score properties
        viewGuiController.bindScore(scoreValue);
        viewGuiController.bindLevel(level);
        viewGuiController.bindLines(lines);

        // Start automatic falling
        initFallingTimeline();
    }

    // -------------------------------
    // Game State Management
    // -------------------------------

    public void startGame() {
        level.set(1);
        lines.set(0);
        scoreValue.set(0);
        score.reset();

        isPause.set(false);
        isGameOver.set(false);

        board.newGame();
        updateFallSpeed();

        // Initialize GUI with new game state
        viewGuiController.initGameView(
                board.getBoardMatrix(),
                board.getViewData(),
                board.getNextBrickViewData()
        );
    }

    public void togglePause() {
        if (isGameOver.get()) return;

        isPause.set(!isPause.get());

        if (isPause.get()) {
            if (fallTimeline != null) fallTimeline.pause();
        } else {
            if (fallTimeline != null) fallTimeline.play();
        }
    }

    public void resumeGame() {
        if (!isGameOver.get()) {
            togglePause();
        }
    }

    public void gameOver() {
        isGameOver.set(true);
        if (fallTimeline != null) {
            fallTimeline.stop();
        }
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

    // -------------------------------
    // Power-up activation
    // -------------------------------
    private void activatePowerUp() {
        viewGuiController.showPowerUpActivated();
        score.addBonus(50);
        scoreValue.set(score.getScore());
    }

    // -------------------------------
    // Automatic falling
    // -------------------------------
    private void initFallingTimeline() {
        fallTimeline = new Timeline(new KeyFrame(
                Duration.millis(BASE_FALL_SPEED),
                e -> {
                    if (!isPause.get() && !isGameOver.get()) {
                        onDownEvent(new MoveEvent(EventType.DOWN, EventSource.AUTO));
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
                            onDownEvent(new MoveEvent(EventType.DOWN, EventSource.AUTO));
                        }
                    }
            ));
            if (!isPause.get() && !isGameOver.get()) {
                fallTimeline.play();
            }
        }
    }

    // -------------------------------
    // Score and Level Management
    // -------------------------------

    public void updateScore(int newScore) {
        scoreValue.set(newScore);
    }

    public void updateLevel(int newLevel) {
        level.set(newLevel);
        updateFallSpeed();
    }

    public void onLinesCleared(int cleared) {
        if (cleared <= 0) return;

        lines.set(lines.get() + cleared);

        int[] pts = {0, 40, 100, 300, 1200};
        int points = pts[Math.min(cleared, 4)] * level.get();
        scoreValue.set(scoreValue.get() + points);

        int newLevel = lines.get() / 10 + 1;
        if (newLevel != level.get()) {
            level.set(newLevel);
            updateFallSpeed();
        }

        score.addLines(cleared);
    }

    // -------------------------------
    // DOWN EVENT
    // -------------------------------
    @Override
    public DownData onDownEvent(MoveEvent event) {
        if (isPause.get() || isGameOver.get()) {
            return null;
        }

        boolean moved = board.moveBrickDown();
        ClearRow clearRow = null;

        if (!moved) {
            // Lock current piece into board
            board.mergeBrickToBackground();

            // Power-up check
            BrickRotator current = board.getCurrentBrick();
            if (current != null && current.isPowerUp()) {
                activatePowerUp();
            }

            // Clear completed rows
            clearRow = board.clearRows();
            if (clearRow != null && clearRow.getClearedRows() != null) {
                int clearedCount = clearRow.getClearedRows().size();
                if (clearedCount > 0) {
                    onLinesCleared(clearedCount);
                }
            }

            // Spawn next piece
            if (!board.createNewBrick()) {
                gameOver();
                viewGuiController.gameOver();
                return null;
            }

        } else if (event.getEventSource() == EventSource.USER) {
            // Soft drop bonus
            scoreValue.set(scoreValue.get() + 1);
            score.add(1);
        }

        // Update GUI with current board state
        viewGuiController.updateBoardMatrix(board.getBoardMatrix());
        viewGuiController.refreshBrick(board.getViewData());
        viewGuiController.refreshNextPiece(board.getNextBrickViewData());

        return new DownData(
                clearRow,
                board.getViewData(),
                board.getNextBrickViewData(),
                board.getBoardMatrix()
        );
    }

    // -------------------------------
    // LEFT / RIGHT / ROTATE
    // -------------------------------
    @Override
    public ViewData onLeftEvent(MoveEvent event) {
        if (isPause.get() || isGameOver.get()) {
            return board.getViewData();
        }

        if (board.moveBrickLeft()) {
            viewGuiController.refreshBrick(board.getViewData());
        }
        return board.getViewData();
    }

    @Override
    public ViewData onRightEvent(MoveEvent event) {
        if (isPause.get() || isGameOver.get()) {
            return board.getViewData();
        }

        if (board.moveBrickRight()) {
            viewGuiController.refreshBrick(board.getViewData());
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
            if (event.getEventType() == EventType.ROTATE_LEFT) {
                board.rotateLeftBrick();
            } else {
                board.rotateRightBrick();
            }
            viewGuiController.refreshBrick(board.getViewData());
        }
        return board.getViewData();
    }

    // -------------------------------
    // NEW GAME
    // -------------------------------
    @Override
    public void createNewGame() {
        startGame();
    }

    // -------------------------------
    // SPAWN NEXT PIECE
    // -------------------------------
    @Override
    public ViewData spawnNextPiece() {
        if (isGameOver.get()) {
            return null;
        }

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

    // -------------------------------
    // SLIDING CONTROL
    // -------------------------------
    public void handleSliding(boolean moveLeftPressed, boolean moveRightPressed) {
        if (isPause.get() || isGameOver.get()) {
            return;
        }

        slideDelay += 100; // called every 100ms

        if (moveLeftPressed && slideDelay >= INITIAL_DELAY) {
            if (board.moveBrickLeft())
                viewGuiController.refreshBrick(board.getViewData());
            slideDelay = INITIAL_DELAY - REPEAT_INTERVAL;
        }

        if (moveRightPressed && slideDelay >= INITIAL_DELAY) {
            if (board.moveBrickRight())
                viewGuiController.refreshBrick(board.getViewData());
            slideDelay = INITIAL_DELAY - REPEAT_INTERVAL;
        }

        if (!moveLeftPressed && !moveRightPressed) {
            slideDelay = 0;
        }
    }

    // -------------------------------
    // Getters for properties
    // -------------------------------
    public BooleanProperty isPauseProperty() {
        return isPause;
    }

    public BooleanProperty isGameOverProperty() {
        return isGameOver;
    }

    public IntegerProperty levelProperty() {
        return level;
    }

    public IntegerProperty linesProperty() {
        return lines;
    }

    public IntegerProperty scoreProperty() {
        return scoreValue;
    }
}