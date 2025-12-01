package com.comp2042;

import com.comp2042.logic.bricks.BrickRotator;

public interface Board {

    // ─────────────────────────────────────────────────────────────
    // Brick movement and rotation
    // ─────────────────────────────────────────────────────────────
    
    boolean moveBrickDown();
    boolean moveBrickLeft();
    boolean moveBrickRight();
    boolean rotateLeftBrick();
    boolean createNewBrick();

    // ─────────────────────────────────────────────────────────────
    // Board state access
    // ─────────────────────────────────────────────────────────────
    int[][] getBoardMatrix();          // full board matrix (including hidden rows)
    ViewData getViewData();
    ViewData getNextBrickViewData();
    Score getScore();

    // ─────────────────────────────────────────────────────────────
    // Game actions
    // ─────────────────────────────────────────────────────────────
    void mergeBrickToBackground();     // lock active brick into board
    ClearRow clearRows();              // check + clear completed lines
    void newGame();                    // reset board state

    // ─────────────────────────────────────────────────────────────
    // Collision checking
    // ─────────────────────────────────────────────────────────────
    boolean canMove(BrickRotator brick, int dx, int dy);

    // ─────────────────────────────────────────────────────────────
    // ✔ NEW REQUIRED METHODS
    // ─────────────────────────────────────────────────────────────

    /**
     * Returns true if the cell at (row, col) is empty.
     * Must support hidden/top rows.
     */
    boolean isCellEmpty(int row, int col);

    /**
     * Returns board width (columns).
     */
    int getWidth();

    /**
     * Returns board height (rows) including hidden rows.
     */
    int getHeight();

    /**
     * Add a brick into the board matrix.
     * Called when a piece is locked or initializing.
     */
    void addBrickToBoard(BrickRotator brick);
}
