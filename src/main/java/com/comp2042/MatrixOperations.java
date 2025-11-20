package com.comp2042;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.stream.Collectors;

public class MatrixOperations {

    // Utility class — no instantiation
    private MatrixOperations() {}

    /**
     * Check if a brick intersects with the board at position (x, y)
     */
    public static boolean intersect(final int[][] matrix, final int[][] brick, int x, int y) {
        for (int i = 0; i < brick.length; i++) {
            for (int j = 0; j < brick[i].length; j++) {
                int boardX = x + j;
                int boardY = y + i;
                if (brick[i][j] != 0) {
                    if (checkOutOfBound(matrix, boardX, boardY) || matrix[boardY][boardX] != 0) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean checkOutOfBound(int[][] matrix, int x, int y) {
        return x < 0 || y < 0 || y >= matrix.length || x >= matrix[0].length;
    }

    /**
     * Deep copy of a 2D matrix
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
     * Merge a brick into the board safely with bounds check
     */
    public static int[][] merge(int[][] board, int[][] brick, int x, int y) {
        int[][] copy = copy(board);

        for (int i = 0; i < brick.length; i++) {
            for (int j = 0; j < brick[i].length; j++) {
                int boardX = x + j;
                int boardY = y + i;

                // ✅ Skip cells outside the board
                if (boardY < 0 || boardY >= copy.length) continue;
                if (boardX < 0 || boardX >= copy[0].length) continue;

                if (brick[i][j] != 0) {
                    copy[boardY][boardX] = brick[i][j];
                }
            }
        }
        return copy;
    }

    /**
     * Check for complete rows, remove them, and calculate score bonus
     */
    public static ClearRow checkRemoving(final int[][] matrix) {
        int[][] tmp = new int[matrix.length][matrix[0].length];
        Deque<int[]> newRows = new ArrayDeque<>();
        List<Integer> clearedRows = new ArrayList<>();

        for (int i = 0; i < matrix.length; i++) {
            int[] tmpRow = new int[matrix[i].length];
            boolean rowToClear = true;
            for (int j = 0; j < matrix[i].length; j++) {
                tmpRow[j] = matrix[i][j];
                if (matrix[i][j] == 0) {
                    rowToClear = false;
                }
            }
            if (rowToClear) {
                clearedRows.add(i);
            } else {
                newRows.add(tmpRow);
            }
        }

        // Rebuild matrix after clearing rows
        for (int i = matrix.length - 1; i >= 0; i--) {
            int[] row = newRows.pollLast();
            if (row != null) {
                tmp[i] = row;
            } else {
                break;
            }
        }

        int scoreBonus = 50 * clearedRows.size() * clearedRows.size();
        return new ClearRow(clearedRows.size(), tmp, scoreBonus);
    }

    /**
     * Deep copy of a list of 2D matrices
     */
    public static List<int[][]> deepCopyList(List<int[][]> list) {
        return list.stream().map(MatrixOperations::copy).collect(Collectors.toList());
    }
}
