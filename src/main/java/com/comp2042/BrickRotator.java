package com.comp2042.logic.bricks;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a Tetris brick with multiple rotation states.
 * Supports power-up bricks.
 */
public class BrickRotator {

    private int currentShape = 0;               // Current rotation index
    private final List<int[][]> shapeMatrix;    // List of rotation matrices
    private boolean powerUp = false;            // Whether this brick is a power-up

    // ============================
    // Constructors
    // ============================

    /** Default constructor initializes empty shape list */
    public BrickRotator() {
        this.shapeMatrix = new ArrayList<>();
    }

    // ============================
    // Power-up Methods
    // ============================

    /** Returns true if this brick is a power-up */
    public boolean isPowerUp() {
        return powerUp;
    }

    /** Sets this brick as a power-up or normal brick */
    public void setPowerUp(boolean powerUp) {
        this.powerUp = powerUp;
    }

    // ============================
    // Shape Management
    // ============================

    /** Returns all rotation shapes */
    public List<int[][]> getShapeMatrix() {
        return shapeMatrix;
    }

    /** Adds a new rotation shape (deep copy for safety) */
    public void addShape(int[][] shape) {
        if (shape != null) {
            shapeMatrix.add(copyMatrix(shape));
        }
    }

    /** Returns the current rotation shape */
    public int[][] getCurrentShape() {
        if (shapeMatrix.isEmpty()) return new int[0][0];
        return shapeMatrix.get(currentShape);
    }

    /** Returns a rotated shape N steps ahead (does not change current index) */
    public int[][] getRotatedShape(int steps) {
        if (shapeMatrix.isEmpty()) return new int[0][0];
        int index = (currentShape + steps) % shapeMatrix.size();
        return shapeMatrix.get(index);
    }

    /** Returns the next rotation shape without changing the current index */
    public NextShapeInfo getNextShape() {
        if (shapeMatrix.isEmpty()) return null;
        int nextIndex = (currentShape + 1) % shapeMatrix.size();
        return new NextShapeInfo(shapeMatrix.get(nextIndex), nextIndex);
    }

    /** Rotates this brick to the next shape */
    public void rotate() {
        if (!shapeMatrix.isEmpty()) {
            currentShape = (currentShape + 1) % shapeMatrix.size();
        }
    }

    /** Sets the current shape index manually (safe) */
    public void setCurrentShape(int index) {
        if (shapeMatrix.isEmpty()) return;
        currentShape = Math.floorMod(index, shapeMatrix.size());
    }

    /** Returns the current shape index */
    public int getCurrentShapeIndex() {
        return currentShape;
    }

    /** Returns the number of rotation shapes */
    public int getShapesCount() {
        return shapeMatrix.size();
    }

    /**
     * Replace this brick’s shapes and power-up status.
     * Deep copies all shapes to avoid shared references.
     */
    public void setBrick(BrickRotator newBrick) {
        if (newBrick == null || newBrick.getShapeMatrix().isEmpty()) return;

        shapeMatrix.clear();
        for (int[][] shape : newBrick.getShapeMatrix()) {
            shapeMatrix.add(copyMatrix(shape));
        }
        currentShape = newBrick.getCurrentShapeIndex();
        powerUp = newBrick.isPowerUp();
    }

    /** Returns true if this brick has at least one shape */
    public boolean hasBrick() {
        return !shapeMatrix.isEmpty();
    }

    // ============================
    // Utility
    // ============================

    /** Creates a deep copy of a 2D matrix */
    private int[][] copyMatrix(int[][] original) {
        int[][] copy = new int[original.length][];
        for (int i = 0; i < original.length; i++) {
            copy[i] = original[i].clone();
        }
        return copy;
    }

    // ============================
    // Nested Class
    // ============================

    /** Holds information about the next shape */
    public static class NextShapeInfo {
        private final int[][] shape;
        private final int shapeIndex;

        public NextShapeInfo(int[][] shape, int shapeIndex) {
            this.shape = shape;
            this.shapeIndex = shapeIndex;
        }

        public int[][] getShape() {
            return shape;
        }

        public int getShapeIndex() {
            return shapeIndex;
        }
    }
}
