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

    // The type of this brick, used for color
    private final BrickType type;

    // Constructor
    public Brick(int startX, int startY, BrickType type) {
        this.x = startX;
        this.y = startY;
        this.type = type;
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
    public Color getColor() {
        return type.getColor();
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

    public BrickType getType() {
        return type;
    }

    /**
     * Enum for Tetris brick types with their unique colors.
     */
    public enum BrickType {
        I(Color.CYAN),
        O(Color.YELLOW),
        T(Color.PURPLE),
        S(Color.GREEN),
        Z(Color.RED),
        J(Color.BLUE),
        L(Color.ORANGE);

        private final Color color;

        BrickType(Color color) {
            this.color = color;
        }

        public Color getColor() {
            return color;
        }
    }
}
