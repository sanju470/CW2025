package com.comp2042.logic.bricks;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Represents a Tetris brick with multiple rotation states.
 * Supports power-up bricks.
 */
public class BrickRotator {

    // ============================
    // Constants
    // ============================

    private static final double POWERUP_CHANCE = 0.05; // 5% chance

    // ============================
    // Fields
    // ============================

    private int currentShape = 0;               // Current rotation index
    private final List<int[][]> shapeMatrix;    // List of rotation matrices
    private PowerUpType powerUp = PowerUpType.NONE; // Power-up type

    // ============================
    // Constructors
    // ============================

    /** Default constructor initializes empty shape list */
    public BrickRotator() {
        this.shapeMatrix = new ArrayList<>();
    }

    /** Constructor with initial shapes */
    public BrickRotator(List<int[][]> shapes) {
        this.shapeMatrix = new ArrayList<>();
        if (shapes != null) {
            for (int[][] shape : shapes) {
                addShape(shape);
            }
        }
        maybeMarkPowerUp(); // assign random power-up on creation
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

    public void setPowerUp(PowerUpType powerUp) {
        this.powerUp = powerUp != null ? powerUp : PowerUpType.NONE;
    }

    /**
     * Randomly assigns a power-up to this brick based on POWERUP_CHANCE.
     */
    public void maybeMarkPowerUp() {
        if (ThreadLocalRandom.current().nextDouble() < POWERUP_CHANCE) {
            PowerUpType[] pool = { PowerUpType.BOMB, PowerUpType.LINE_CLEARER, PowerUpType.TIME_SLOW };
            int idx = ThreadLocalRandom.current().nextInt(pool.length);
            this.powerUp = pool[idx];
        }
    }

    // ============================
    // Shape Management
    // ============================

    public List<int[][]> getShapeMatrix() {
        return shapeMatrix;
    }

    public void addShape(int[][] shape) {
        if (shape != null) {
            shapeMatrix.add(copyMatrix(shape));
        }
    }

    public int[][] getCurrentShape() {
        if (shapeMatrix.isEmpty()) return new int[0][0];
        return shapeMatrix.get(currentShape);
    }

    public int[][] getRotatedShape(int steps) {
        if (shapeMatrix.isEmpty()) return new int[0][0];
        int index = Math.floorMod(currentShape + steps, shapeMatrix.size());
        return shapeMatrix.get(index);
    }

    public NextShapeInfo getNextShape() {
        if (shapeMatrix.isEmpty()) return null;
        int nextIndex = (currentShape + 1) % shapeMatrix.size();
        return new NextShapeInfo(shapeMatrix.get(nextIndex), nextIndex);
    }

    public void rotate() {
        if (!shapeMatrix.isEmpty()) {
            currentShape = (currentShape + 1) % shapeMatrix.size();
        }
    }

    public void rotateCounter() {
        if (!shapeMatrix.isEmpty()) {
            currentShape = (currentShape - 1 + shapeMatrix.size()) % shapeMatrix.size();
        }
    }

    public void setCurrentShape(int index) {
        if (!shapeMatrix.isEmpty()) {
            currentShape = Math.floorMod(index, shapeMatrix.size());
        }
    }

    public int getCurrentShapeIndex() {
        return currentShape;
    }

    public int getShapesCount() {
        return shapeMatrix.size();
    }

    /** Replace this brick’s shapes and power-up status */
    public void setBrick(BrickRotator newBrick) {
        if (newBrick == null || newBrick.getShapeMatrix().isEmpty()) return;

        shapeMatrix.clear();
        for (int[][] shape : newBrick.getShapeMatrix()) {
            shapeMatrix.add(copyMatrix(shape));
        }
        currentShape = newBrick.getCurrentShapeIndex();
        powerUp = newBrick.getPowerUp();
    }

    public boolean hasBrick() {
        return !shapeMatrix.isEmpty();
    }

    // ============================
    // Utility
    // ============================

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
