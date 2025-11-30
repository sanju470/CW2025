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

    /**
     * CRITICAL FIX: Get the integer type ID (1-7) for board storage
     * This ensures compatibility with SimpleBoard's typeId system
     */
    public int getTypeId() {
        return type.ordinal() + 1; // Converts enum to 1-7
    }

    /**
     * CRITICAL FIX: Convert integer type ID back to BrickType
     */
    public static BrickType fromTypeId(int typeId) {
        if (typeId < 1 || typeId > 7) {
            return BrickType.I; // Default fallback
        }
        return BrickType.values()[typeId - 1];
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
        I(Color.CYAN),      // Type ID: 1
        J(Color.BLUE),      // Type ID: 2
        L(Color.ORANGE),    // Type ID: 3
        O(Color.YELLOW),    // Type ID: 4
        S(Color.GREEN),     // Type ID: 5
        T(Color.PURPLE),    // Type ID: 6
        Z(Color.RED);       // Type ID: 7

        private final Color color;

        BrickType(Color color) {
            this.color = color;
        }

        public Color getColor() {
            return color;
        }

        /**
         * Get color by type ID for direct compatibility with SimpleBoard
         */
        public static Color getColorByTypeId(int typeId) {
            if (typeId < 1 || typeId > 7) {
                return Color.WHITE; // Fallback
            }
            return values()[typeId - 1].getColor();
        }
    }
}