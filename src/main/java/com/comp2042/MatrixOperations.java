package com.comp2042;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Utility class for Tetris matrix operations:
 * - Collision detection
 * - Brick merging
 * - Row clearing
 * - Matrix deep copies
 */
public final class MatrixOperations {

    // Prevent instantiation
    private MatrixOperations() {}

    /**
     * Check if a brick intersects with the board at position (x, y)
     *
     * @param matrix the board matrix
     * @param brick the brick matrix
     * @param x horizontal position
     * @param y vertical position
     * @return true if intersects (collision or out-of-bounds)
     */
    public static boolean intersect(final int[][] matrix, final int[][] brick, int x, int y) {
        for (int i = 0; i < brick.length; i++) {
            for (int j = 0; j < brick[i].length; j++) {
                int boardX = x + j;
                int boardY = y + i;

                if (brick[i][j] != 0) {
                    if (isOutOfBound(matrix, boardX, boardY) || matrix[boardY][boardX] != 0) {
                        return true; // Collision detected
                    }
                }
            }
        }
        return false; // No collision
    }

    /**
     * Check if the coordinate is out-of-bounds
     */
    private static boolean isOutOfBound(int[][] matrix, int x, int y) {
        return x < 0 || y < 0 || y >= matrix.length || x >= matrix[0].length;
    }

    /**
     * Deep copy a 2D matrix
     */
    public static int[][] copy(int[][] original) {
        int[][] result = new int[original.length][];
        for (int i = 0; i < original.length; i++) {
            result[i] = new int[original[i].length];
            System.arraycopy(original[i], 0, result[i], 0, original[i].length);
        }
        return result;
    }

    /**
     * Merge a brick into the board at position (x, y)
     *
     * @param board the board matrix
     * @param brick the brick matrix
     * @param x horizontal position
     * @param y vertical position
     * @return new board matrix with brick merged
     */
    public static int[][] merge(int[][] board, int[][] brick, int x, int y) {
        int[][] merged = copy(board);

        for (int i = 0; i < brick.length; i++) {
            for (int j = 0; j < brick[i].length; j++) {
                int boardX = x + j;
                int boardY = y + i;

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
     * Clear completed rows and calculate score bonus
     *
     * @param matrix the board matrix
     * @return ClearRow object containing number of cleared lines, updated matrix, score, and cleared row indices
     */
    public static ClearRow checkRemoving(final int[][] matrix) {
        int rows = matrix.length;
        int cols = matrix[0].length;

        int[][] tmp = new int[rows][cols];
        Deque<int[]> newRows = new ArrayDeque<>();
        List<Integer> clearedRows = new ArrayList<>();

        for (int i = 0; i < rows; i++) {
            boolean fullRow = true;
            int[] copyRow = new int[cols];

            for (int j = 0; j < cols; j++) {
                copyRow[j] = matrix[i][j];
                if (matrix[i][j] == 0) fullRow = false;
            }

            if (fullRow) {
                clearedRows.add(i);
            } else {
                newRows.add(copyRow);
            }
        }

        // Fill matrix from bottom to top
        for (int i = rows - 1; i >= 0; i--) {
            int[] row = newRows.pollLast();
            tmp[i] = row != null ? row : new int[cols]; // Empty row if none
        }

        // Score: 50 * number of lines squared
        int scoreBonus = 50 * clearedRows.size() * clearedRows.size();

        return new ClearRow(clearedRows.size(), tmp, scoreBonus, clearedRows);
    }

    /**
     * Deep copy a list of 2D matrices
     */
    public static List<int[][]> deepCopyList(List<int[][]> list) {
        return list.stream().map(MatrixOperations::copy).collect(Collectors.toList());
    }
}
