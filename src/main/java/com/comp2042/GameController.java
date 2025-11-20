package com.comp2042;

import com.comp2042.logic.bricks.BrickRotator;

/**
 * GameController handles user input events and game logic.
 */
public class GameController implements InputEventListener {

    // Typical Tetris board size: 20 rows × 10 columns
    private final SimpleBoard board = new SimpleBoard(20, 10);
    private final GuiController viewGuiController;

    public GameController(GuiController c) {
        this.viewGuiController = c;

        // 1️⃣ Spawn the first brick
        board.createNewBrick();

        // 2️⃣ Set input listener for user controls
        viewGuiController.setEventListener(this);

        // 3️⃣ Initialize the GUI with board matrix and current brick
        viewGuiController.initGameView(board.getBoardMatrix(), board.getViewData());

        // 4️⃣ Bind score property to GUI (if label exists)
        viewGuiController.bindScore(board.getScore().scoreProperty());
    }

    /**
     * Called when a power-up brick lands.
     * Adds visual effect and score bonus.
     */
    private void activatePowerUp() {
        viewGuiController.showPowerUpActivated();
        board.getScore().add(50);
    }

    @Override
    public DownData onDownEvent(MoveEvent event) {
        boolean canMove = board.moveBrickDown();
        ClearRow clearRow = null;

        if (!canMove) {
            BrickRotator landedBrick = board.getCurrentBrick();

            // Merge brick into background
            board.mergeBrickToBackground();

            // Activate power-up if applicable
            if (landedBrick.isPowerUp()) {
                activatePowerUp();
            }

            // Clear completed rows
            clearRow = board.clearRows();
            if (clearRow.getLinesRemoved() > 0) {
                board.getScore().add(clearRow.getScoreBonus());
            }

            // Spawn next brick; if fails → game over
            if (board.createNewBrick()) {
                viewGuiController.gameOver();
            }

            // Refresh GUI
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

        // Spawn first brick for the new game
        board.createNewBrick();

        // Refresh GUI with correct board and brick positions
        viewGuiController.initGameView(board.getBoardMatrix(), board.getViewData());
    }
}
