package com.comp2042;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Utility class providing matrix operations for Tetris game logic.
 * Contains static methods for collision detection, matrix manipulation,
 * and row clearing calculations. All methods are thread-safe.
 */
public final class MatrixOperations {

    /**
     * Private constructor to prevent instantiation - this is a utility class.
     */
    private MatrixOperations() {}

    /**
     * Checks if a brick intersects with the board matrix at the specified position.
     * Determines if a brick can be placed at (x, y) without collisions.
     *
     * @param matrix The game board matrix (0=empty, 1-7=brick types)
     * @param brick The brick matrix to check (0=empty, 1-7=filled)
     * @param x Horizontal position (column) to place the brick
     * @param y Vertical position (row) to place the brick
     * @return true if the brick would intersect with existing bricks or board boundaries, false otherwise
     */
    public static boolean intersect(final int[][] matrix, final int[][] brick, int x, int y) {
        for (int i = 0; i < brick.length; i++) {
            for (int j = 0; j < brick[i].length; j++) {
                int boardX = x + j;
                int boardY = y + i;

                if (brick[i][j] != 0) {
                    if (isOutOfBound(matrix, boardX, boardY) || matrix[boardY][boardX] != 0) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Checks if coordinates are outside the matrix boundaries.
     *
     * @param matrix The matrix to check bounds against
     * @param x Horizontal coordinate (column index)
     * @param y Vertical coordinate (row index)
     * @return true if coordinates are outside matrix bounds, false otherwise
     */
    private static boolean isOutOfBound(int[][] matrix, int x, int y) {
        return x < 0 || y < 0 || y >= matrix.length || x >= matrix[0].length;
    }

    /**
     * Creates a deep copy of a 2D integer matrix.
     *
     * @param original The matrix to copy (may be null)
     * @return New deep copy of the matrix, or null if original is null
     */
    public static int[][] copy(int[][] original) {
        if (original == null) {
            return null;
        }

        int[][] result = new int[original.length][];
        for (int i = 0; i < original.length; i++) {
            if (original[i] != null) {
                result[i] = new int[original[i].length];
                System.arraycopy(original[i], 0, result[i], 0, original[i].length);
            }
        }
        return result;
    }

    /**
     * Merges a brick into the board matrix at the specified position.
     * Creates a new matrix with the brick placed at (x, y).
     *
     * @param board The original board matrix
     * @param brick The brick matrix to merge (0=empty, 1-7=filled)
     * @param x Horizontal position (column) to place the brick
     * @param y Vertical position (row) to place the brick
     * @return New matrix with brick merged into board
     */
    public static int[][] merge(int[][] board, int[][] brick, int x, int y) {
        int[][] merged = copy(board);

        for (int i = 0; i < brick.length; i++) {
            for (int j = 0; j < brick[i].length; j++) {
                int boardX = x + j;
                int boardY = y + i;

                // Skip if brick cell would be placed outside board
                if (boardY < 0 || boardY >= merged.length) continue;
                if (boardX < 0 || boardX >= merged[0].length) continue;

                if (brick[i][j] != 0) {
                    merged[boardY][boardX] = brick[i][j];
                }
            }
        }

        return merged;
    }

    /**
     * Checks for and removes completed rows from the matrix.
     * Calculates score bonus based on number of lines cleared.
     * Follows standard Tetris scoring: 50 * lines² points.
     *
     * @param matrix The board matrix to check for completed rows
     * @return ClearRow object containing new matrix, cleared row indices, and score bonus
     * @throws IllegalArgumentException if matrix is empty or not rectangular
     */
    public static ClearRow checkRemoving(final int[][] matrix) {
        if (matrix.length == 0) {
            throw new IllegalArgumentException("Matrix must have at least one row");
        }

        int rows = matrix.length;
        int cols = matrix[0].length;

        // Validate matrix is rectangular (all rows same length)
        for (int i = 1; i < rows; i++) {
            if (matrix[i].length != cols) {
                throw new IllegalArgumentException("Matrix must be rectangular (all rows same length)");
            }
        }

        int[][] tmp = new int[rows][cols];
        Deque<int[]> newRows = new ArrayDeque<>();
        List<Integer> clearedRows = new ArrayList<>();

        // Identify full rows and prepare non-full rows for new matrix
        for (int i = 0; i < rows; i++) {
            boolean fullRow = true;
            int[] copyRow = new int[cols];

            for (int j = 0; j < cols; j++) {
                copyRow[j] = matrix[i][j];
                if (matrix[i][j] == 0) {
                    fullRow = false;
                }
            }

            if (fullRow) {
                clearedRows.add(i); // Track which rows were cleared
            } else {
                newRows.add(copyRow); // Keep non-full rows
            }
        }

        // Build new matrix from bottom up (Tetris gravity)
        for (int i = rows - 1; i >= 0; i--) {
            int[] row = newRows.pollLast();
            tmp[i] = row != null ? row : new int[cols]; // Fill top with empty rows
        }

        // Calculate score bonus: 50 points per line × lines cleared squared
        int linesCleared = clearedRows.size();
        int scoreBonus = 50 * linesCleared * linesCleared;

        return new ClearRow(linesCleared, tmp, scoreBonus, clearedRows);
    }

    /**
     * Creates a deep copy of a list of 2D integer matrices.
     *
     * @param list The list of matrices to copy (may be null)
     * @return New list containing deep copies of all matrices, empty list if input is null
     */
    public static List<int[][]> deepCopyList(List<int[][]> list) {
        if (list == null) {
            return new ArrayList<>();
        }

        return list.stream()
                .map(MatrixOperations::copy)
                .collect(Collectors.toList());
    }
}