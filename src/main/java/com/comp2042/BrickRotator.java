package com.comp2042.logic.bricks;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a Tetris brick with multiple rotation states.
 * Supports power-up bricks.
 */
public class BrickRotator {

    private int currentShape = 0;             // Current rotation index
    private final List<int[][]> shapeMatrix;  // List of rotation matrices
    private boolean powerUp = false;          // Whether this brick is a power-up

    // ============================
    // Constructors
    // ============================

    public BrickRotator() {
        this.shapeMatrix = new ArrayList<>();
    }

    /**
     * Creates a brick with given shapes and power-up status
     */
    public BrickRotator(List<int[][]> shapes, boolean isPowerUp) {
        this.shapeMatrix = new ArrayList<>();
        if (shapes != null) {
            shapeMatrix.addAll(shapes);
        }
        this.powerUp = isPowerUp;
    }

    // ============================
    // Power-up Methods
    // ============================

    /** Check if this brick is a power-up */
    public boolean isPowerUp() {
        return powerUp;
    }

    /** Set whether this brick is a power-up */
    public void setPowerUp(boolean powerUp) {
        this.powerUp = powerUp;
    }

    // ============================
    // Shape Management
    // ============================

    /** Get all rotation shapes */
    public List<int[][]> getShapeMatrix() {
        return shapeMatrix;
    }

    /** Add a new shape/rotation */
    public void addShape(int[][] shape) {
        if (shape != null) shapeMatrix.add(shape);
    }

    /** Get the current rotation shape */
    public int[][] getCurrentShape() {
        if (shapeMatrix.isEmpty()) return new int[0][0];
        return shapeMatrix.get(currentShape);
    }

    /** Get the next rotation shape without changing the current index */
    public NextShapeInfo getNextShape() {
        if (shapeMatrix.isEmpty()) return null;
        int nextIndex = (currentShape + 1) % shapeMatrix.size();
        return new NextShapeInfo(shapeMatrix.get(nextIndex), nextIndex);
    }

    /** Rotate to the next shape */
    public void rotate() {
        if (!shapeMatrix.isEmpty()) {
            currentShape = (currentShape + 1) % shapeMatrix.size();
        }
    }

    /** Set current shape index manually */
    public void setCurrentShape(int index) {
        if (!shapeMatrix.isEmpty()) {
            currentShape = index % shapeMatrix.size();
        }
    }

    /** Get current shape index */
    public int getCurrentShapeIndex() {
        return currentShape;
    }

    /** Get brick type as string */
    public String getBrickTypeName() {
        return powerUp ? "PowerUpBrick" : "NormalBrick";
    }

    /** Replace this brick with another brick’s shapes and power-up status */
    public void setBrick(BrickRotator newBrick) {
        if (newBrick == null || newBrick.getShapeMatrix().isEmpty()) return;

        this.shapeMatrix.clear();
        this.shapeMatrix.addAll(newBrick.getShapeMatrix());
        this.currentShape = newBrick.getCurrentShapeIndex();
        this.powerUp = newBrick.isPowerUp();
    }

    // ============================
    // Utilities
    // ============================

    /** Check if the brick has any shapes */
    public boolean hasBrick() {
        return !shapeMatrix.isEmpty();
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
