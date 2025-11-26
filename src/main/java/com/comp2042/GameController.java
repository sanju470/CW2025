package com.comp2042;

import com.comp2042.logic.bricks.BrickRotator;
import javafx.scene.input.KeyEvent;

public class GameController implements InputEventListener {

    private final SimpleBoard board = new SimpleBoard();
    private final GuiController viewGuiController;

    // Sliding control
    private int slideDelay = 0;
    private static final int INITIAL_DELAY = 200; // ms before repeating movement
    private static final int REPEAT_INTERVAL = 50; // ms repeat interval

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

        // Bind score property
        viewGuiController.bindScore(board.getScore().scoreProperty());
    }

    /* ------------------------
       POWER-UP ACTIVATION
       ------------------------ */
    private void activatePowerUp() {
        viewGuiController.showPowerUpActivated();
        board.getScore().add(50);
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

            // Clear lines
            clearRow = board.clearRows();

            // Spawn next brick
            if (!board.createNewBrick()) {
                viewGuiController.gameOver();
            }
        } else {
            if (event.getEventSource() == EventSource.USER) {
                board.getScore().add(1); // soft drop bonus
            }
        }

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
        return board.getViewData();
    }

    @Override
    public ViewData onRightEvent(MoveEvent event) {
        board.moveBrickRight();
        return board.getViewData();
    }

    @Override
    public ViewData onRotateEvent(MoveEvent event) {
        board.rotateLeftBrick();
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
       SLIDING
       ------------------------ */
    public void handleSliding(boolean moveLeftPressed, boolean moveRightPressed) {
        slideDelay += 100; // called every 100ms from GUI timeline

        if (moveLeftPressed && slideDelay >= INITIAL_DELAY) {
            board.moveBrickLeft();
            viewGuiController.refreshBrick(board.getViewData());
            slideDelay = INITIAL_DELAY - REPEAT_INTERVAL;
        }

        if (moveRightPressed && slideDelay >= INITIAL_DELAY) {
            board.moveBrickRight();
            viewGuiController.refreshBrick(board.getViewData());
            slideDelay = INITIAL_DELAY - REPEAT_INTERVAL;
        }

        if (!moveLeftPressed && !moveRightPressed) {
            slideDelay = 0;
        }
    }
}
