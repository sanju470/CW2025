package com.comp2042;

import com.comp2042.logic.bricks.BrickRotator;

/**
 * GameController handles user input events and game logic.
 */
public class GameController implements InputEventListener {

    // Changed type to SimpleBoard to access getCurrentBrick()
    private SimpleBoard board = new SimpleBoard(25, 10);
    private final GuiController viewGuiController;

    public GameController(GuiController c) {
        viewGuiController = c;

        // Create the first brick
        board.createNewBrick();

        // Set input listener for user controls
        viewGuiController.setEventListener(this);

        // Initialize the GUI with board matrix and view data
        viewGuiController.initGameView(board.getBoardMatrix(), board.getViewData());

        // Bind score property to GUI
        viewGuiController.bindScore(board.getScore().scoreProperty());
    }

    /**
     * Called when a power-up brick lands.
     * Add power-up effects or score bonuses here.
     */
    private void activatePowerUp() {
        // Show visual feedback for power-up
        viewGuiController.showPowerUpActivated();

        // Award bonus score
        board.getScore().add(50);

        // Optional additional effects:
        // viewGuiController.flashScreen();
        // viewGuiController.slowGameSpeed();
        // viewGuiController.shakeBoard();
        // board.triggerExplosionEffect();
    }

    @Override
    public DownData onDownEvent(MoveEvent event) {
        boolean canMove = board.moveBrickDown();
        ClearRow clearRow = null;

        if (!canMove) {
            // Get the current brick before merging
            BrickRotator landedBrick = board.getCurrentBrick();

            // Merge brick into background
            board.mergeBrickToBackground();

            // Activate power-up if this brick has one
            if (landedBrick.isPowerUp()) {
                activatePowerUp();
            }

            // Clear completed rows and add bonus score if any
            clearRow = board.clearRows();
            if (clearRow.getLinesRemoved() > 0) {
                board.getScore().add(clearRow.getScoreBonus());
            }

            // Spawn the next brick; if fails → game over
            if (board.createNewBrick()) {
                viewGuiController.gameOver();
            }

            // Refresh the game board in GUI
            viewGuiController.refreshGameBackground(board.getBoardMatrix());

        } else {
            // Soft drop by user → reward 1 point
            if (event.getEventSource() == EventSource.USER) {
                board.getScore().add(1);
            }
        }

        return new DownData(clearRow, board.getViewData());
    }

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

    @Override
    public void createNewGame() {
        board.newGame();
        viewGuiController.refreshGameBackground(board.getBoardMatrix());
    }
}
