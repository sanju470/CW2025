package com.comp2042;

import com.comp2042.logic.bricks.BrickRotator;

/**
 * GameController handles input and game logic.
 * It processes movement, rotation, scoring, power-ups,
 * ghost-piece movement, next-brick preview, and game-over state.
 */
public class GameController implements InputEventListener {

    private final SimpleBoard board = new SimpleBoard(20, 10);
    private final GuiController viewGuiController;

    public GameController(GuiController controller) {
        this.viewGuiController = controller;

        // Link GUI → GameController for events
        viewGuiController.setEventListener(this);

        // Initialize fresh board
        board.newGame();
        board.createNewBrick();

        // Initial GUI state
        viewGuiController.initGameView(
                board.getBoardMatrix(),
                board.getViewData(),
                board.getNextBrickViewData()
        );

        // Bind score property
        viewGuiController.bindScore(board.getScore().scoreProperty());
    }

    /* =========================================================
       POWER-UP ACTIVATION
       ========================================================= */
    private void activatePowerUp() {
        viewGuiController.showPowerUpActivated();
        board.getScore().add(50);
    }

    /* =========================================================
       MAIN DOWN EVENT
       ========================================================= */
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

            // Apply score from ClearRow if exists
            if (clearRow != null && clearRow.getLinesRemoved() > 0) {
                board.getScore().add(clearRow.getScoreBonus());
            }

            // Spawn next → failure = game over
            if (!board.createNewBrick()) {
                viewGuiController.gameOver();
            }

            // GUI updates: background, moving brick, next brick
            viewGuiController.refreshGameBackground(board.getBoardMatrix());
            viewGuiController.refreshBrick(board.getViewData());
            viewGuiController.refreshNextPiece(board.getNextBrickViewData());

        } else {
            // Soft drop reward
            if (event.getEventSource() == EventSource.USER) {
                board.getScore().add(1);
            }
        }

        // DownData returned to GUI
        return new DownData(
                clearRow,
                board.getViewData(),
                board.getNextBrickViewData(),
                board.getBoardMatrix()
        );
    }

    /* =========================================================
       LEFT / RIGHT / ROTATE EVENTS
       ========================================================= */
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

    /* =========================================================
       NEW GAME
       ========================================================= */
    @Override
    public void createNewGame() {
        board.newGame();

        if (!board.createNewBrick()) {
            viewGuiController.gameOver();
            return;
        }

        viewGuiController.initGameView(
                board.getBoardMatrix(),
                board.getViewData(),
                board.getNextBrickViewData()
        );
    }
}
