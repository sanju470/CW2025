package com.comp2042.logic.bricks;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Represents a Tetris brick with multiple fixed rotation states.
 * Each brick has immutable orientations and optional power-ups.
 * This class is responsible for all rotation logic and state.
 */
public class BrickRotator {

    // ============================
    // Fields
    // ============================

    private final List<int[][]> orientations;  // List of rotation matrices
    private int currentIndex = 0;              // Current rotation index
    private PowerUpType powerUp = PowerUpType.NONE;

    // ============================
    // Constructors
    // ============================

    /**
     * Creates a BrickRotator with a predefined list of rotation matrices.
     *
     * @param shapes List of int[][] representing rotation states
     */
    public BrickRotator(List<int[][]> shapes) {
        if (shapes == null || shapes.isEmpty()) {
            throw new IllegalArgumentException("A brick must have at least one orientation.");
        }
        // Deep copy to prevent external mutation
        this.orientations = shapes.stream()
                .map(this::copyMatrix)
                .collect(Collectors.toList());
    }

    /**
     * Creates an empty BrickRotator. Shapes can be added later via addShape().
     */
    public BrickRotator() {
        this.orientations = new ArrayList<>();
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
     * Alias for legacy calls.
     */
    public int getOrientationIndex() {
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

    /**
     * Returns the next rotation index (clockwise).
     */
    private int getNextIndex() {
        return (currentIndex + 1) % getShapesCount();
    }

    /**
     * Deep copy a 2D matrix to prevent external mutation.
     */
    private int[][] copyMatrix(int[][] original) {
        int[][] copy = new int[original.length][];
        for (int i = 0; i < original.length; i++) {
            copy[i] = original[i].clone();
        }
        return copy;
    }

    // ============================
    // Nested Classes
    // ============================

    /**
     * Represents the next rotation state for preview or validation.
     */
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
