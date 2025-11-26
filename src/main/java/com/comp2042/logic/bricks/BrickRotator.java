package com.comp2042.logic.bricks;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Represents a Tetris brick with multiple fixed rotation states.
 * Each brick has immutable orientations, a type ID for color mapping, and optional power-ups.
 */
public class BrickRotator {

    // ============================
    // Fields
    // ============================

    private final List<int[][]> orientations;  // List of rotation matrices
    private int currentIndex = 0;              // Current rotation index
    private PowerUpType powerUp = PowerUpType.NONE;
    private final int brickType;               // Color/type ID (1-7)

    // ============================
    // Constructors
    // ============================

    /**
     * Creates a BrickRotator with a predefined list of rotation matrices.
     *
     * @param shapes List of int[][] representing rotation states
     * @param typeId Integer representing brick type/color (1-7)
     */
    public BrickRotator(List<int[][]> shapes, int typeId) {
        if (shapes == null || shapes.isEmpty()) {
            throw new IllegalArgumentException("A brick must have at least one orientation.");
        }
        this.orientations = shapes.stream()
                .map(this::copyMatrix)
                .collect(Collectors.toList());
        this.brickType = typeId;
        assignTypeIdToShapes(); // ensure matrix values match brick type
    }

    /**
     * Creates an empty BrickRotator. Shapes can be added later via addShape().
     * Type ID must be set manually in this case.
     */
    public BrickRotator(int typeId) {
        this.orientations = new ArrayList<>();
        this.brickType = typeId;
    }

    // ============================
    // Shape Management
    // ============================

    /**
     * Adds a new rotation state to the brick.
     *
     * @param shape 2D array representing the shape
     */
    public void addShape(int[][] shape) {
        if (shape != null) {
            this.orientations.add(copyMatrix(shape));
            assignTypeIdToShape(this.orientations.size() - 1); // ensure correct type
        }
    }

    /**
     * Returns a deep copy of the current shape.
     */
    public int[][] getCurrentShape() {
        if (orientations.isEmpty()) return null;
        return copyMatrix(orientations.get(currentIndex));
    }

    /**
     * Returns the next rotation state info (shape + index) for preview.
     */
    public NextShapeInfo getNextShapeInfo() {
        if (orientations.isEmpty()) return null;
        int nextIndex = getNextIndex();
        return new NextShapeInfo(orientations.get(nextIndex), nextIndex);
    }

    /**
     * Rotate clockwise to the next orientation.
     */
    public void rotate() {
        currentIndex = getNextIndex();
    }

    /**
     * Rotate counter-clockwise.
     */
    public void rotateCounter() {
        currentIndex = Math.floorMod(currentIndex - 1, getShapesCount());
    }

    /**
     * Set the rotation to a specific index.
     */
    public void setOrientation(int index) {
        currentIndex = Math.floorMod(index, getShapesCount());
    }

    /**
     * Alias for legacy method support.
     */
    public void setCurrentShape(int index) {
        setOrientation(index);
    }

    /**
     * Returns the current rotation index.
     */
    public int getCurrentShapeIndex() {
        return currentIndex;
    }

    /**
     * Returns the total number of rotation states.
     */
    public int getShapesCount() {
        return orientations.size();
    }

    /**
     * Checks if this brick has any shape defined.
     */
    public boolean hasBrick() {
        return !orientations.isEmpty();
    }

    /**
     * Returns the height (number of rows) of the current shape matrix.
     * Useful for spawn calculations in SimpleBoard.
     */
    public int getShapeHeight() {
        if (orientations.isEmpty()) return 0;
        return orientations.get(currentIndex).length;
    }

    /**
     * Returns the brick type ID for color mapping.
     */
    public int getBrickType() {
        return brickType;
    }

    // ============================
    // Power-up Methods
    // ============================

    public boolean isPowerUp() {
        return powerUp != PowerUpType.NONE;
    }

    public PowerUpType getPowerUp() {
        return powerUp;
    }

    public void setPowerUp(PowerUpType type) {
        this.powerUp = type != null ? type : PowerUpType.NONE;
    }

    // ============================
    // Utility
    // ============================

    private int getNextIndex() {
        return (currentIndex + 1) % getShapesCount();
    }

    private int[][] copyMatrix(int[][] original) {
        int[][] copy = new int[original.length][];
        for (int i = 0; i < original.length; i++) {
            copy[i] = original[i].clone();
        }
        return copy;
    }

    /**
     * Assigns the brick type ID to all non-zero cells of all rotation matrices.
     */
    private void assignTypeIdToShapes() {
        for (int i = 0; i < orientations.size(); i++) {
            assignTypeIdToShape(i);
        }
    }

    /**
     * Assigns the brick type ID to a single shape (rotation matrix).
     */
    private void assignTypeIdToShape(int index) {
        int[][] shape = orientations.get(index);
        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (shape[r][c] != 0) shape[r][c] = brickType;
            }
        }
    }

    // ============================
    // Nested Classes
    // ============================

    public static class NextShapeInfo {
        private final int[][] shape;
        private final int shapeIndex;

        public NextShapeInfo(int[][] shape, int shapeIndex) {
            this.shape = new int[shape.length][];
            for (int i = 0; i < shape.length; i++) {
                this.shape[i] = shape[i].clone();
            }
            this.shapeIndex = shapeIndex;
        }

        public int[][] getShape() {
            int[][] copy = new int[shape.length][];
            for (int i = 0; i < shape.length; i++) {
                copy[i] = shape[i].clone();
            }
            return copy;
        }

        public int getShapeIndex() {
            return shapeIndex;
        }
    }

    // ============================
    // Power-up Enum
    // ============================

    public enum PowerUpType {
        NONE,        // No power-up
        BOMB,        // Clears area around cell
        LINE_CLEARER,// Clears extra line(s)
        TIME_SLOW    // Slows drop speed temporarily
    }
}
