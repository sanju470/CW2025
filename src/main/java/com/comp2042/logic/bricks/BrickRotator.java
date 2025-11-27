package com.comp2042.logic.bricks;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Represents a Tetris brick with multiple fixed rotation states.
 * Each brick has immutable orientations, a type ID for color mapping,
 * and optional power-ups.
 */
public class BrickRotator {

    // ============================
    // Fields
    // ============================

    private final List<int[][]> orientations;   // Rotation matrices
    private int currentIndex = 0;               // Current rotation index
    private PowerUpType powerUp = PowerUpType.NONE;
    private final int brickType;                // Color/type ID (1–7)

    // ============================
    // Constructors
    // ============================

    /**
     * Creates a BrickRotator with predefined rotation matrices.
     *
     * @param shapes list of int[][] rotation states
     * @param typeId color/type ID (1–7)
     */
    public BrickRotator(List<int[][]> shapes, int typeId) {
        if (shapes == null || shapes.isEmpty()) {
            throw new IllegalArgumentException("A brick must have at least one orientation.");
        }
        this.orientations = shapes.stream()
                .map(this::copyMatrix)
                .collect(Collectors.toList());

        this.brickType = typeId;
        assignTypeIdToShapes();
    }

    /**
     * Creates an empty BrickRotator. Shapes must be added manually.
     */
    public BrickRotator(int typeId) {
        this.orientations = new ArrayList<>();
        this.brickType = typeId;
    }

    // ============================
    // Shape Management
    // ============================

    /**
     * Adds a new rotation state.
     */
    public void addShape(int[][] shape) {
        if (shape != null) {
            orientations.add(copyMatrix(shape));
            assignTypeIdToShape(orientations.size() - 1);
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
     * Get next rotation info without applying it.
     */
    public NextShapeInfo getNextShapeInfo() {
        if (orientations.isEmpty()) return null;
        int nextIndex = getNextIndex();
        return new NextShapeInfo(orientations.get(nextIndex), nextIndex);
    }

    public void rotate() {
        currentIndex = getNextIndex();
    }

    public void rotateCounter() {
        currentIndex = Math.floorMod(currentIndex - 1, getShapesCount());
    }

    public void setOrientation(int index) {
        currentIndex = Math.floorMod(index, getShapesCount());
    }

    public void setCurrentShape(int index) {
        setOrientation(index);
    }

    public int getCurrentShapeIndex() {
        return currentIndex;
    }

    public int getShapesCount() {
        return orientations.size();
    }

    public boolean hasBrick() {
        return !orientations.isEmpty();
    }

    public int getShapeHeight() {
        if (orientations.isEmpty()) return 0;
        return orientations.get(currentIndex).length;
    }

    public int getBrickType() {
        return brickType;
    }

    // ============================
    // Power-Up Methods
    // ============================

    public boolean isPowerUp() {
        return powerUp != PowerUpType.NONE;
    }

    public PowerUpType getPowerUp() {
        return powerUp;
    }

    public void setPowerUp(PowerUpType type) {
        this.powerUp = (type != null ? type : PowerUpType.NONE);
    }

    // ============================
    // Utility Methods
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
     * Applies brick type ID to all nonzero cells.
     */
    private void assignTypeIdToShapes() {
        for (int i = 0; i < orientations.size(); i++) {
            assignTypeIdToShape(i);
        }
    }

    private void assignTypeIdToShape(int index) {
        int[][] shape = orientations.get(index);
        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (shape[r][c] != 0) shape[r][c] = brickType;
            }
        }
    }

    // ============================
    // Helpful New Methods (no gameplay changes)
    // ============================

    /**
     * Returns relative brick cell coordinates (r, c) where the block exists.
     * Does NOT modify existing game behavior — just a helper if needed.
     */
    public List<int[]> getRelativeCells() {
        List<int[]> blocks = new ArrayList<>();
        int[][] shape = orientations.get(currentIndex);

        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (shape[r][c] != 0) {
                    blocks.add(new int[] { r, c });
                }
            }
        }
        return blocks;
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
    // Power-Up Enum
    // ============================

    public enum PowerUpType {
        NONE,
        BOMB,
        LINE_CLEARER,
        TIME_SLOW
    }

    // Add this inside BrickRotator class
    public int[][] getShape(int index) {
        return copyMatrix(orientations.get(Math.floorMod(index, getShapesCount())));
    }

    public int getTotalOrientations() {
        return getShapesCount();
    }

}
