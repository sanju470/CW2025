package com.comp2042;

import com.comp2042.logic.bricks.BrickRotator;

/**
 * Interface defining the core game board operations for a Tetris game.
 * Handles brick movement, rotation, collision detection, and game state management.
 * Acts as the central controller for game logic and state.
 */
public interface Board {

    /**
     * Attempts to move the current active brick down by one cell.
     *
     * @return true if the brick was successfully moved down, false if blocked
     */
    boolean moveBrickDown();

    /**
     * Attempts to move the current active brick left by one cell.
     *
     * @return true if the brick was successfully moved left, false if blocked
     */
    boolean moveBrickLeft();

    /**
     * Attempts to move the current active brick right by one cell.
     *
     * @return true if the brick was successfully moved right, false if blocked
     */
    boolean moveBrickRight();

    /**
     * Attempts to rotate the current active brick clockwise.
     *
     * @return true if the brick was successfully rotated, false if rotation was blocked
     */
    boolean rotateLeftBrick();

    /**
     * Creates and spawns a new brick at the top of the board.
     * Called when the current brick becomes locked in place.
     *
     * @return true if a new brick was successfully created, false if game over
     */
    boolean createNewBrick();

    /**
     * Gets the current state of the game board matrix.
     * The matrix represents all placed bricks (background) and empty cells.
     *
     * @return 2D array representing the board state (0=empty, 1-7=brick types)
     */
    int[][] getBoardMatrix();

    /**
     * Gets the view data needed to render the current game state.
     * Includes both the background and the current active brick.
     *
     * @return ViewData object containing all information for rendering
     */
    ViewData getViewData();

    /**
     * Gets the view data for the next brick preview.
     * Used to display the upcoming piece to the player.
     *
     * @return ViewData object for the next brick preview
     */
    ViewData getNextBrickViewData();

    /**
     * Gets the current score object.
     *
     * @return Score object containing points, level, and line count
     */
    Score getScore();

    /**
     * Merges the current active brick into the background board.
     * Called when a brick can no longer move down (locked in place).
     */
    void mergeBrickToBackground();

    /**
     * Checks for and clears any completed rows on the board.
     *
     * @return ClearRow object containing information about cleared rows
     */
    ClearRow clearRows();

    /**
     * Resets the board to start a new game.
     * Clears all bricks, resets score, and initializes a new starting state.
     */
    void newGame();

    /**
     * Checks if a brick can move to a specified position.
     * Performs collision detection against board boundaries and placed bricks.
     *
     * @param brick The brick to check movement for
     * @param dx    Horizontal movement delta (-1 for left, 1 for right, 0 for none)
     * @param dy    Vertical movement delta (1 for down, 0 for none)
     * @return true if the brick can move to the specified position, false otherwise
     */
    boolean canMove(BrickRotator brick, int dx, int dy);

    /**
     * Checks if a specific cell on the board is empty.
     *
     * @param row The row index to check
     * @param col The column index to check
     * @return true if the cell is empty, false if occupied or out of bounds
     */
    boolean isCellEmpty(int row, int col);

    /**
     * Gets the width of the game board in cells.
     *
     * @return Board width (typically 10 for standard Tetris)
     */
    int getWidth();

    /**
     * Gets the height of the game board in cells.
     *
     * @return Board height (typically 20 for standard Tetris)
     */
    int getHeight();

    /**
     * Adds a brick to the board as the new active piece.
     * Typically used by brick generators to introduce new bricks.
     *
     * @param brick The BrickRotator to add to the board
     */
    void addBrickToBoard(BrickRotator brick);
}