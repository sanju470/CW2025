package com.comp2042;

import com.comp2042.logic.bricks.BrickRotator;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;

/**
 * Main game controller handling inputs, game state, score, and board updates.
 */
public class GameController implements InputEventListener {

    private final SimpleBoard board = new SimpleBoard();
    private final GuiController viewGuiController;

    // Sliding control
    private int slideDelay = 0;
    private static final int INITIAL_DELAY = 200; // ms before repeating movement
    private static final int REPEAT_INTERVAL = 50; // ms repeat interval

    // Timeline for automatic falling
    private Timeline fallTimeline;
    private static final int BASE_FALL_SPEED = 1000; // ms

    public GameController(GuiController controller) {
        this.viewGuiController = controller;

        // Link GUI → GameController for events
        viewGuiController.setEventListener(this);

        // Initialize fresh board
        board.newGame();

        // Initial GUI state
        viewGuiController.initGameView(
                board.getBoardMatrix(),
                board.getViewData(),
                board.getNextBrickViewData()
        );

        // Bind score, level, and lines to GUI labels
        viewGuiController.bindScore(board.getScore().scoreProperty());
        viewGuiController.bindLevel(board.getScore().levelProperty());
        viewGuiController.bindLines(board.getScore().linesProperty());

        // Start automatic falling
        initFallingTimeline();
    }

    /* ------------------------
       POWER-UP ACTIVATION
    ------------------------ */
    private void activatePowerUp() {
        viewGuiController.showPowerUpActivated();
        board.getScore().add(50); // fixed bonus points for power-up
    }

    /* ------------------------
       AUTOMATIC FALLING
    ------------------------ */
    private void initFallingTimeline() {
        fallTimeline = new Timeline(new KeyFrame(Duration.millis(BASE_FALL_SPEED), e -> {
            onDownEvent(new MoveEvent(EventType.DOWN, EventSource.AUTO));
        }));
        fallTimeline.setCycleCount(Timeline.INDEFINITE);
        fallTimeline.play();
    }

    private void updateFallSpeed() {
        int level = board.getScore().getLevel();
        int speed = Math.max(100, BASE_FALL_SPEED - (level - 1) * 50); // speed increases per level
        fallTimeline.stop();
        fallTimeline.getKeyFrames().clear();
        fallTimeline.getKeyFrames().add(new KeyFrame(Duration.millis(speed), e -> {
            onDownEvent(new MoveEvent(EventType.DOWN, EventSource.AUTO));
        }));
        fallTimeline.play();
    }

    /* ------------------------
       DOWN EVENT
    ------------------------ */
    @Override
    public DownData onDownEvent(MoveEvent event) {
        boolean moved = board.moveBrickDown();
        ClearRow clearRow = null;

        if (!moved) {
            // Land → merge into board
            board.mergeBrickToBackground();

            // Power-up check
            BrickRotator current = board.getCurrentBrick();
            if (current != null && current.isPowerUp()) {
                activatePowerUp();
            }

            // Clear full rows after locking
            clearRow = board.clearRows();

            // Update falling speed after possible level change
            updateFallSpeed();

            // Spawn next brick
            if (!board.createNewBrick()) {
                viewGuiController.gameOver();
            }
        } else {
            // Soft drop bonus only for user-initiated down moves
            if (event.getEventSource() == EventSource.USER) {
                board.getScore().add(1);
            }
        }

        viewGuiController.refreshBrick(board.getViewData());
        viewGuiController.refreshNextPiece(board.getNextBrickViewData());

        return new DownData(
                clearRow,
                board.getViewData(),
                board.getNextBrickViewData(),
                board.getBoardMatrix()
        );
    }

    /* ------------------------
       LEFT / RIGHT / ROTATE EVENTS
    ------------------------ */
    @Override
    public ViewData onLeftEvent(MoveEvent event) {
        board.moveBrickLeft();
        viewGuiController.refreshBrick(board.getViewData());
        return board.getViewData();
    }

    @Override
    public ViewData onRightEvent(MoveEvent event) {
        board.moveBrickRight();
        viewGuiController.refreshBrick(board.getViewData());
        return board.getViewData();
    }

    @Override
    public ViewData onRotateEvent(MoveEvent event) {
        BrickRotator brick = board.getCurrentBrick();
        if (brick != null) {
            board.rotateLeftBrick();
        }
        viewGuiController.refreshBrick(board.getViewData());
        return board.getViewData();
    }

    /* ------------------------
       NEW GAME
    ------------------------ */
    @Override
    public void createNewGame() {
        board.newGame();
        viewGuiController.initGameView(
                board.getBoardMatrix(),
                board.getViewData(),
                board.getNextBrickViewData()
        );
        updateFallSpeed();
    }

    /* ------------------------
       SPAWN NEXT PIECE
    ------------------------ */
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

    /* ------------------------
       SLIDING CONTROL
    ------------------------ */
    public void handleSliding(boolean moveLeftPressed, boolean moveRightPressed) {
        slideDelay += 100; // called every 100ms from GUI timeline

        if (moveLeftPressed && slideDelay >= INITIAL_DELAY) {
            if (board.moveBrickLeft()) {
                viewGuiController.refreshBrick(board.getViewData());
            }
            slideDelay = INITIAL_DELAY - REPEAT_INTERVAL;
        }

        if (moveRightPressed && slideDelay >= INITIAL_DELAY) {
            if (board.moveBrickRight()) {
                viewGuiController.refreshBrick(board.getViewData());
            }
            slideDelay = INITIAL_DELAY - REPEAT_INTERVAL;
        }

        if (!moveLeftPressed && !moveRightPressed) {
            slideDelay = 0;
        }
    }
}
