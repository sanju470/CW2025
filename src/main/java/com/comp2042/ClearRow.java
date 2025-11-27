package com.comp2042;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents the result of clearing rows on the Tetris board.
 * Includes number of lines removed, the new board state, score bonus, and which rows were cleared.
 */
public final class ClearRow {

    private final int linesRemoved;
    private final int[][] newMatrix;
    private final int scoreBonus;
    private final List<Integer> clearedRows;

    /**
     * Constructor.
     *
     * @param linesRemoved Number of rows cleared.
     * @param newMatrix The updated board matrix after rows are cleared.
     * @param scoreBonus Bonus points awarded for clearing lines.
     * @param clearedRows List of cleared row indices (from top to bottom).
     */
    public ClearRow(int linesRemoved, int[][] newMatrix, int scoreBonus, List<Integer> clearedRows) {
        this.linesRemoved = linesRemoved;
        this.newMatrix = copyMatrix(newMatrix); // deep copy
        this.scoreBonus = scoreBonus;
        this.clearedRows = new ArrayList<>(clearedRows); // copy to prevent external modification
    }

    public int getLinesRemoved() {
        return linesRemoved;
    }

    public int[][] getNewMatrix() {
        return copyMatrix(newMatrix); // return a deep copy to avoid external changes
    }

    public int getScoreBonus() {
        return scoreBonus;
    }

    public List<Integer> getClearedRows() {
        return new ArrayList<>(clearedRows); // return a copy
    }

    /**
     * Utility method to deep-copy a 2D int array.
     *
     * @param matrix the original matrix
     * @return a deep copy of the matrix
     */
    private static int[][] copyMatrix(int[][] matrix) {
        int[][] copy = new int[matrix.length][];
        for (int i = 0; i < matrix.length; i++) {
            copy[i] = matrix[i].clone();
        }
        return copy;
    }
}
