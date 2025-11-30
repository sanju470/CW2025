package com.comp2042.logic.bricks;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a Tetris brick with multiple rotation states.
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
     * FIXED: Preserves original type IDs from shape definitions
     */
    public BrickRotator(List<int[][]> shapes, int typeId) {
        if (shapes == null || shapes.isEmpty()) {
            throw new IllegalArgumentException("A brick must have at least one orientation.");
        }

        this.brickType = typeId;
        this.orientations = new ArrayList<>();

        // FIX: Preserve original type IDs - don't overwrite them!
        // Your shape definitions already have correct type IDs (1-7)
        for (int[][] shape : shapes) {
            // Create a deep copy of the original shape
            int[][] shapeCopy = copyMatrix(shape);
            this.orientations.add(shapeCopy);
        }

        // Debug: Verify shapes have correct type IDs
        System.out.println("Created BrickRotator type: " + brickType);
        for (int i = 0; i < orientations.size(); i++) {
            int[][] shape = orientations.get(i);
            System.out.println("Shape " + i + " type IDs: ");
            for (int r = 0; r < shape.length; r++) {
                for (int c = 0; c < shape[r].length; c++) {
                    if (shape[r][c] != 0) {
                        System.out.print(shape[r][c] + " ");
                    }
                }
            }
            System.out.println();
        }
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

    /** Adds a new rotation state with proper type assignment. */
    public void addShape(int[][] shape) {
        if (shape != null) {
            // Apply type ID to the shape before adding
            int[][] fixedShape = new int[shape.length][];
            for (int r = 0; r < shape.length; r++) {
                fixedShape[r] = new int[shape[r].length];
                for (int c = 0; c < shape[r].length; c++) {
                    fixedShape[r][c] = (shape[r][c] != 0) ? brickType : 0;
                }
            }
            orientations.add(fixedShape);
        }
    }

    /** Returns a deep copy of the current shape. */
    public int[][] getCurrentShape() {
        if (orientations.isEmpty()) return null;
        return copyMatrix(orientations.get(currentIndex));
    }

    /** Returns a specific rotation shape by index. */
    public int[][] getShape(int index) {
        if (orientations.isEmpty()) return null;
        return copyMatrix(orientations.get(Math.floorMod(index, getShapesCount())));
    }

    /** Get number of rotations. */
    public int getTotalOrientations() {
        return getShapesCount();
    }

    /** Rotate clockwise. */
    public void rotate() {
        currentIndex = getNextIndex();
    }

    /** Rotate counter-clockwise. */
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

    /**
     * Creates a deep copy of a matrix
     */
    private int[][] copyMatrix(int[][] original) {
        if (original == null) return null;

        int[][] copy = new int[original.length][];
        for (int i = 0; i < original.length; i++) {
            if (original[i] != null) {
                copy[i] = new int[original[i].length];
                System.arraycopy(original[i], 0, copy[i], 0, original[i].length);
            }
        }
        return copy;
    }

    /** Returns relative coordinates of filled cells. */
    public List<int[]> getRelativeCells() {
        List<int[]> blocks = new ArrayList<>();
        if (orientations.isEmpty()) return blocks;

        int[][] shape = orientations.get(currentIndex);
        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (shape[r][c] != 0) {
                    blocks.add(new int[]{r, c});
                }
            }
        }
        return blocks;
    }

    // ============================
    // Nested Classes
    // ============================

    public static class NextShapeInfo {
        public static final int PREVIEW_SIZE = 4;
        public static final int PREVIEW_CELL_SIZE = 20;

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

        public int[][] getCenteredPreviewShape() {
            int[][] centered = new int[PREVIEW_SIZE][PREVIEW_SIZE];
            if (shape == null) return centered;

            int startRow = (PREVIEW_SIZE - shape.length) / 2;
            int startCol = (PREVIEW_SIZE - shape[0].length) / 2;

            for (int r = 0; r < shape.length && startRow + r < PREVIEW_SIZE; r++) {
                for (int c = 0; c < shape[r].length && startCol + c < PREVIEW_SIZE; c++) {
                    if (startRow + r >= 0 && startCol + c >= 0) {
                        centered[startRow + r][startCol + c] = shape[r][c];
                    }
                }
            }
            return centered;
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
}