package com.comp2042.logic.bricks;

import java.util.ArrayList;
import java.util.List;

/**
 * Manages rotation states and orientations of a Tetris brick.
 * Handles clockwise and counter-clockwise rotation, shape indexing,
 * and includes support for power-up bricks.
 */
public class BrickRotator {

    private final List<int[][]> orientations;
    private int currentIndex = 0;
    private PowerUpType powerUp = PowerUpType.NONE;
    private final int brickType;

    /**
     * Constructs a BrickRotator with predefined shapes.
     *
     * @param shapes List of 2D matrices representing all rotation states
     * @param typeId Numeric identifier for the brick type (1-7)
     * @throws IllegalArgumentException if shapes is null or empty
     */
    public BrickRotator(List<int[][]> shapes, int typeId) {
        if (shapes == null || shapes.isEmpty()) {
            throw new IllegalArgumentException("A brick must have at least one orientation.");
        }

        this.brickType = typeId;
        this.orientations = new ArrayList<>();

        for (int[][] shape : shapes) {
            int[][] shapeCopy = copyMatrix(shape);
            this.orientations.add(shapeCopy);
        }
    }

    /**
     * Constructs an empty BrickRotator for dynamic shape building.
     * Use addShape() to populate orientations.
     *
     * @param typeId Numeric identifier for the brick type (1-7)
     */
    public BrickRotator(int typeId) {
        this.orientations = new ArrayList<>();
        this.brickType = typeId;
    }

    /**
     * Adds a shape orientation to the rotator.
     * Converts non-zero values to the brick type ID for consistency.
     *
     * @param shape 2D matrix representing one rotation state
     */
    public void addShape(int[][] shape) {
        if (shape != null) {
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

    /**
     * Gets the current shape orientation.
     *
     * @return Copy of the current 2D shape matrix, or null if no shapes exist
     */
    public int[][] getCurrentShape() {
        if (orientations.isEmpty()) return null;
        return copyMatrix(orientations.get(currentIndex));
    }

    /**
     * Gets a specific shape orientation by index.
     *
     * @param index The orientation index (wraps around using modulo)
     * @return Copy of the requested 2D shape matrix, or null if no shapes exist
     */
    public int[][] getShape(int index) {
        if (orientations.isEmpty()) return null;
        return copyMatrix(orientations.get(Math.floorMod(index, getShapesCount())));
    }

    /**
     * Gets the total number of orientation states.
     *
     * @return Number of available shapes/rotations
     */
    public int getTotalOrientations() {
        return getShapesCount();
    }

    /**
     * Rotates the brick clockwise to the next orientation.
     */
    public void rotate() {
        currentIndex = getNextIndex();
    }

    /**
     * Rotates the brick counter-clockwise to the previous orientation.
     */
    public void rotateCounter() {
        currentIndex = Math.floorMod(currentIndex - 1, getShapesCount());
    }

    /**
     * Sets the current orientation to a specific index.
     *
     * @param index The orientation index (wraps around using modulo)
     */
    public void setOrientation(int index) {
        currentIndex = Math.floorMod(index, getShapesCount());
    }

    /**
     * Alias for setOrientation().
     *
     * @param index The orientation index to set as current
     */
    public void setCurrentShape(int index) {
        setOrientation(index);
    }

    /**
     * Gets the index of the current orientation.
     *
     * @return Current orientation index (0 to shapesCount-1)
     */
    public int getCurrentShapeIndex() {
        return currentIndex;
    }

    /**
     * Gets the number of available shape orientations.
     *
     * @return Count of shapes in the orientations list
     */
    public int getShapesCount() {
        return orientations.size();
    }

    /**
     * Checks if the rotator has any brick shapes loaded.
     *
     * @return true if shapes are available, false otherwise
     */
    public boolean hasBrick() {
        return !orientations.isEmpty();
    }

    /**
     * Gets the height of the current shape in cells.
     *
     * @return Height (number of rows) of the current shape, or 0 if no shapes
     */
    public int getShapeHeight() {
        if (orientations.isEmpty()) return 0;
        return orientations.get(currentIndex).length;
    }

    /**
     * Gets the numeric brick type identifier.
     *
     * @return Brick type ID (1-7)
     */
    public int getBrickType() {
        return brickType;
    }

    /**
     * Checks if this brick has a power-up applied.
     *
     * @return true if power-up is not NONE, false otherwise
     */
    public boolean isPowerUp() {
        return powerUp != PowerUpType.NONE;
    }

    /**
     * Gets the current power-up type.
     *
     * @return The active PowerUpType
     */
    public PowerUpType getPowerUp() {
        return powerUp;
    }

    /**
     * Sets a power-up type for this brick.
     *
     * @param type The power-up type to apply (null becomes NONE)
     */
    public void setPowerUp(PowerUpType type) {
        this.powerUp = (type != null ? type : PowerUpType.NONE);
    }

    /**
     * Calculates the next orientation index with wrap-around.
     *
     * @return Next index in the rotation sequence
     */
    private int getNextIndex() {
        return (currentIndex + 1) % getShapesCount();
    }

    /**
     * Creates a deep copy of a 2D matrix.
     *
     * @param original The matrix to copy
     * @return New copy of the matrix, or null if original is null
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

    /**
     * Gets the positions of all filled cells in the current shape relative to its top-left corner.
     *
     * @return List of [row, column] pairs for each filled cell
     */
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

    /**
     * Utility class for handling next brick preview information.
     * Includes methods for centering shapes in a preview display.
     */
    public static class NextShapeInfo {
        /** Default size for the preview grid (cells) */
        public static final int PREVIEW_SIZE = 4;
        /** Default size of each preview cell in pixels */
        public static final int PREVIEW_CELL_SIZE = 20;

        private final int[][] shape;
        private final int shapeIndex;

        /**
         * Constructs a NextShapeInfo with shape data and index.
         *
         * @param shape 2D matrix of the shape
         * @param shapeIndex Index of this shape in rotation sequence
         */
        public NextShapeInfo(int[][] shape, int shapeIndex) {
            this.shape = new int[shape.length][];
            for (int i = 0; i < shape.length; i++) {
                this.shape[i] = shape[i].clone();
            }
            this.shapeIndex = shapeIndex;
        }

        /**
         * Gets a copy of the shape matrix.
         *
         * @return Deep copy of the shape matrix
         */
        public int[][] getShape() {
            int[][] copy = new int[shape.length][];
            for (int i = 0; i < shape.length; i++) {
                copy[i] = shape[i].clone();
            }
            return copy;
        }

        /**
         * Gets the shape index.
         *
         * @return Index of this shape in rotation sequence
         */
        public int getShapeIndex() {
            return shapeIndex;
        }

        /**
         * Centers the shape in a PREVIEW_SIZE x PREVIEW_SIZE grid.
         * Useful for display in next-piece preview windows.
         *
         * @return Centered shape in a PREVIEW_SIZE grid
         */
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

    /**
     * Enumeration of possible power-up types for special bricks.
     */
    public enum PowerUpType {
        /** No power-up (regular brick) */
        NONE,
        /** Bomb brick that clears surrounding cells */
        BOMB,
        /** Brick that clears entire lines */
        LINE_CLEARER,
        /** Brick that slows down game time */
        TIME_SLOW
    }
}