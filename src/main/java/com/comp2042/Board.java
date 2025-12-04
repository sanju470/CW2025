package com.comp2042;

import com.comp2042.logic.bricks.BrickRotator;

/**
 * The Board interface defines the core functionality for a Tetris-like game board.
 * It manages the game grid, brick movement, collision detection, scoring, and game state.
 *
 * <p>The board consists of a 2D matrix where cells can be occupied by bricks or empty.
 * It supports hidden rows (above the visible play area) where new bricks are spawned.</p>
 *
 * <p>Implementations of this interface handle:</p>
 * <ul>
 *   <li>Brick movement (down, left, right)</li>
 *   <li>Brick rotation</li>
 *   <li>Collision detection</li>
 *   <li>Row clearing and scoring</li>
 *   <li>Game state management</li>
 * </ul>
 *
 * @see BrickRotator
 * @see ViewData
 * @see Score
 * @see ClearRow
 */
public interface Board {

    // ─────────────────────────────────────────────────────────────
    // Brick movement and rotation
    // ─────────────────────────────────────────────────────────────

    /**
     * Attempts to move the active brick down by one row.
     *
     * @return {@code true} if the brick was successfully moved down,
     *         {@code false} if movement was blocked (brick has landed)
     */
    boolean moveBrickDown();

    /**
     * Attempts to move the active brick left by one column.
     *
     * @return {@code true} if the brick was successfully moved left,
     *         {@code false} if movement was blocked by board boundaries
     *         or existing bricks
     */
    boolean moveBrickLeft();

    /**
     * Attempts to move the active brick right by one column.
     *
     * @return {@code true} if the brick was successfully moved right,
     *         {@code false} if movement was blocked by board boundaries
     *         or existing bricks
     */
    boolean moveBrickRight();

    /**
     * Attempts to rotate the active brick counter-clockwise.
     *
     * @return {@code true} if the brick was successfully rotated,
     *         {@code false} if rotation was blocked by wall kicks
     *         or would cause collisions
     */
    boolean rotateLeftBrick();

    /**
     * Creates a new brick and places it at the top of the board.
     * This is typically called after the previous brick has been locked in place.
     *
     * @return {@code true} if a new brick was successfully created and placed,
     *         {@code false} if the game is over (no space for new brick)
     */
    boolean createNewBrick();

    // ─────────────────────────────────────────────────────────────
    // Board state access
    // ─────────────────────────────────────────────────────────────

    /**
     * Returns the complete board matrix including hidden rows.
     * The matrix uses integer values where 0 typically represents an empty cell,
     * and non-zero values represent different brick types or colors.
     *
     * @return a 2D integer array representing the complete board state
     */
    int[][] getBoardMatrix();

    /**
     * Returns the view data for the current game state.
     * This includes the current board state and the active brick's position.
     *
     * @return {@link ViewData} object containing current game view information
     */
    ViewData getViewData();

    /**
     * Returns the view data for the next brick to be spawned.
     * This is typically used for preview displays.
     *
     * @return {@link ViewData} object containing the next brick's information
     */
    ViewData getNextBrickViewData();

    /**
     * Returns the current score object.
     *
     * @return {@link Score} object representing the current game score
     */
    Score getScore();

    // ─────────────────────────────────────────────────────────────
    // Game actions
    // ─────────────────────────────────────────────────────────────

    /**
     * Merges the currently active brick into the background board.
     * This method is called when a brick can no longer move down
     * (has landed), locking it into place on the board.
     */
    void mergeBrickToBackground();

    /**
     * Checks for and clears any completed rows from the board.
     * A row is considered complete when all cells in that row are occupied.
     *
     * @return {@link ClearRow} object containing information about
     *         which rows were cleared and any effects
     */
    ClearRow clearRows();

    /**
     * Resets the board to start a new game.
     * This method should clear all bricks, reset the score,
     * and prepare the board for a new game session.
     */
    void newGame();

    // ─────────────────────────────────────────────────────────────
    // Collision checking
    // ─────────────────────────────────────────────────────────────

    /**
     * Checks if the specified brick can be moved by the given offsets
     * without colliding with board boundaries or existing bricks.
     *
     * @param brick the brick to check movement for
     * @param dx the horizontal movement offset (positive for right, negative for left)
     * @param dy the vertical movement offset (positive for down, negative for up)
     * @return {@code true} if the brick can be moved to the specified position,
     *         {@code false} if the movement would cause a collision
     */
    boolean canMove(BrickRotator brick, int dx, int dy);

    // ─────────────────────────────────────────────────────────────
    // ✔ NEW REQUIRED METHODS
    // ─────────────────────────────────────────────────────────────

    /**
     * Checks if the specified cell is empty (not occupied by any brick).
     * This method must support checking cells in hidden rows (top rows
     * above the visible play area).
     *
     * @param row the row index (0-based, includes hidden rows)
     * @param col the column index (0-based)
     * @return {@code true} if the cell is empty, {@code false} if occupied
     * @throws IndexOutOfBoundsException if row or column are out of bounds
     */
    boolean isCellEmpty(int row, int col);

    /**
     * Returns the width of the board in columns.
     * This represents the visible play area width.
     *
     * @return the number of columns in the board
     */
    int getWidth();

    /**
     * Returns the total height of the board in rows, including hidden rows.
     * Hidden rows are typically used for brick spawning above the visible area.
     *
     * @return the total number of rows in the board matrix (visible + hidden)
     */
    int getHeight();

    /**
     * Adds a brick to the board matrix at its current position.
     * This method is called when a piece is locked into place or during
     * board initialization. The brick's cells are merged into the board
     * matrix at their respective positions.
     *
     * @param brick the brick to add to the board
     */
    void addBrickToBoard(BrickRotator brick);
}