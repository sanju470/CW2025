package com.comp2042.logic.bricks;

import javafx.scene.paint.Color;
import java.util.List;

/**
 * Abstract base class representing a Tetris brick (tetromino).
 * Handles brick position, type, color, and shape matrix definitions.
 * Each concrete brick subclass defines its specific rotation states.
 */
public abstract class Brick {

    private int x;
    private int y;
    private final BrickType type;

    /**
     * Constructs a new brick at the specified starting position.
     *
     * @param startX The starting X-coordinate of the brick
     * @param startY The starting Y-coordinate of the brick
     * @param type   The type of tetromino brick
     */
    public Brick(int startX, int startY, BrickType type) {
        this.x = startX;
        this.y = startY;
        this.type = type;
    }

    /**
     * Gets the shape matrix representing all rotation states of this brick.
     * Each int[][] in the list represents one rotation state (0=empty, 1=occupied).
     *
     * @return List of 2D arrays representing the brick's rotation states
     */
    public abstract List<int[][]> getShapeMatrix();

    /**
     * Gets the color associated with this brick type.
     *
     * @return The brick's color
     */
    public Color getColor() {
        return type.getColor();
    }

    /**
     * Gets the numeric type identifier for this brick (1-7).
     *
     * @return Integer from 1 to 7 representing the brick type
     */
    public int getTypeId() {
        return type.ordinal() + 1;
    }

    /**
     * Converts a numeric type identifier to its corresponding BrickType.
     *
     * @param typeId The numeric type identifier (1-7)
     * @return The corresponding BrickType, or BrickType.I if invalid
     */
    public static BrickType fromTypeId(int typeId) {
        if (typeId < 1 || typeId > 7) {
            return BrickType.I;
        }
        return BrickType.values()[typeId - 1];
    }

    /**
     * Gets the current X-coordinate of the brick.
     *
     * @return The X-coordinate
     */
    public int getX() {
        return x;
    }

    /**
     * Sets the X-coordinate of the brick.
     *
     * @param x The new X-coordinate
     */
    public void setX(int x) {
        this.x = x;
    }

    /**
     * Gets the current Y-coordinate of the brick.
     *
     * @return The Y-coordinate
     */
    public int getY() {
        return y;
    }

    /**
     * Sets the Y-coordinate of the brick.
     *
     * @param y The new Y-coordinate
     */
    public void setY(int y) {
        this.y = y;
    }

    /**
     * Gets the type of this brick.
     *
     * @return The BrickType enum value
     */
    public BrickType getType() {
        return type;
    }

    /**
     * Enumeration of all possible Tetris brick types with their associated colors.
     * Follows standard Tetris coloring scheme.
     */
    public enum BrickType {
        /** I-shaped brick (cyan) */
        I(Color.CYAN),
        /** J-shaped brick (blue) */
        J(Color.BLUE),
        /** L-shaped brick (orange) */
        L(Color.ORANGE),
        /** O-shaped brick (yellow) */
        O(Color.YELLOW),
        /** S-shaped brick (green) */
        S(Color.GREEN),
        /** T-shaped brick (purple) */
        T(Color.PURPLE),
        /** Z-shaped brick (red) */
        Z(Color.RED);

        private final Color color;

        /**
         * Constructs a BrickType with the specified color.
         *
         * @param color The color associated with this brick type
         */
        BrickType(Color color) {
            this.color = color;
        }

        /**
         * Gets the color associated with this brick type.
         *
         * @return The brick type's color
         */
        public Color getColor() {
            return color;
        }

        /**
         * Gets the color for a given numeric type identifier.
         *
         * @param typeId The numeric type identifier (1-7)
         * @return The corresponding color, or white if invalid
         */
        public static Color getColorByTypeId(int typeId) {
            if (typeId < 1 || typeId > 7) {
                return Color.WHITE;
            }
            return values()[typeId - 1].getColor();
        }
    }
}