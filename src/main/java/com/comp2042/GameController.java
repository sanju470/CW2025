package com.comp2042;

import com.comp2042.logic.bricks.BrickRotator;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;

/**
 * GameController: Handles game logic, falling, user input, and board updates.
 */
public class GameController implements InputEventListener {

    private final SimpleBoard board = new SimpleBoard();
    private final GuiController viewGuiController;

    /** Score system */
    private final Score score = new Score();
    public Score getScore() { return score; }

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
        viewGuiController.bindScore(score.scoreProperty());
        viewGuiController.bindLevel(score.levelProperty());
        viewGuiController.bindLines(score.linesProperty());

        // Start automatic falling
        initFallingTimeline();
    }

    // -------------------------------
    // Power-up activation
    // -------------------------------
    private void activatePowerUp() {
        viewGuiController.showPowerUpActivated();
        score.addBonus(50);
    }

    // -------------------------------
    // Automatic falling
    // -------------------------------
    private void initFallingTimeline() {
        fallTimeline = new Timeline(new KeyFrame(
                Duration.millis(BASE_FALL_SPEED),
                e -> onDownEvent(new MoveEvent(EventType.DOWN, EventSource.AUTO))
        ));
        fallTimeline.setCycleCount(Timeline.INDEFINITE);
        fallTimeline.play();
    }

    private void updateFallSpeed() {
        int level = score.getLevel();
        int speed = Math.max(100, BASE_FALL_SPEED - (level - 1) * 50);

        fallTimeline.stop();
        fallTimeline.getKeyFrames().clear();
        fallTimeline.getKeyFrames().add(new KeyFrame(
                Duration.millis(speed),
                e -> onDownEvent(new MoveEvent(EventType.DOWN, EventSource.AUTO))
        ));
        fallTimeline.play();
    }

    // -------------------------------
    // DOWN EVENT
    // -------------------------------
    @Override
    public DownData onDownEvent(MoveEvent event) {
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
                if (clearedCount > 0) score.addLines(clearedCount);
            }

            // Adjust fall speed
            updateFallSpeed();

            // Spawn next piece
            if (!board.createNewBrick()) {
                viewGuiController.gameOver();
            }

        } else if (event.getEventSource() == EventSource.USER) {
            // Soft drop bonus
            score.add(1);
        }

        // Refresh GUI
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
        if (board.moveBrickLeft()) {
            viewGuiController.refreshBrick(board.getViewData());
        }
        return board.getViewData();
    }

    @Override
    public ViewData onRightEvent(MoveEvent event) {
        if (board.moveBrickRight()) {
            viewGuiController.refreshBrick(board.getViewData());
        }
        return board.getViewData();
    }

    @Override
    public ViewData onRotateEvent(MoveEvent event) {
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
        board.newGame();
        score.reset();

        viewGuiController.initGameView(
                board.getBoardMatrix(),
                board.getViewData(),
                board.getNextBrickViewData()
        );

        updateFallSpeed();
    }

    // -------------------------------
    // SPAWN NEXT PIECE
    // -------------------------------
    @Override
    public ViewData spawnNextPiece() {
        boolean created = board.createNewBrick();
        if (!created) {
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
}
