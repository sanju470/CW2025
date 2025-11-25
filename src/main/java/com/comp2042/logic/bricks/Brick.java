package com.comp2042.logic.bricks;

import javafx.scene.paint.Color;
import java.util.List;

/**
 * Abstract base class for all Tetris bricks.
 * Provides position, shape matrix, and color functionality.
 *
 * Rotation logic has been removed since BrickRotator handles rotation.
 */
public abstract class Brick {

    // Current position of the brick on the board
    private int x; // column
    private int y; // row

    // Constructor
    public Brick(int startX, int startY) {
        this.x = startX;
        this.y = startY;
    }

    /**
     * Returns the list of shape matrices for all rotation states of the brick.
     * Each matrix is a 2D array of 0s and 1s.
     *
     * @return List of int[][] matrices
     */
    public abstract List<int[][]> getShapeMatrix();

    /**
     * Returns the unique JavaFX Color associated with this brick type.
     *
     * @return Color of the brick
     */
    public abstract Color getColor();

    // Getters and setters for position
    public int getX() {
        return x;
    }

    public void setX(int x) {
        this.x = x;
    }

    public int getY() {
        return y;
    }

    public void setY(int y) {
        this.y = y;
    }
}
