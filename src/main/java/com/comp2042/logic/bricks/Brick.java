package com.comp2042.logic.bricks;

import javafx.scene.paint.Color;
import java.util.List;

/**
 * Abstract base class for all Tetris bricks.
 * Provides position, shape matrix, and color functionality.
 */
public abstract class Brick {

    // Current position of the brick on the board
    private int x; // column
    private int y; // row

    // Current rotation index
    private int rotationIndex = 0;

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

    /**
     * Get the current rotation matrix
     *
     * @return int[][] representing current rotation
     */
    public int[][] getCurrentMatrix() {
        List<int[][]> shapes = getShapeMatrix();
        return shapes.get(rotationIndex % shapes.size());
    }

    /**
     * Rotate the brick clockwise
     */
    public void rotate() {
        rotationIndex = (rotationIndex + 1) % getShapeMatrix().size();
    }

    /**
     * Rotate the brick counter-clockwise
     */
    public void rotateCounter() {
        rotationIndex = (rotationIndex - 1 + getShapeMatrix().size()) % getShapeMatrix().size();
    }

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

    public int getRotationIndex() {
        return rotationIndex;
    }
}
