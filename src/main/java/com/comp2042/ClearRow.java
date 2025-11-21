package com.comp2042;

import com.comp2042.logic.bricks.Brick;
import com.comp2042.logic.board.Board;
import com.comp2042.logic.board.Cell;

import java.util.ArrayList;
import java.util.List;

/**
 * Handles clearing full rows on the board and detecting power-ups in those rows.
 */
public final class ClearRow {

    private final int linesRemoved;
    private final int[][] newMatrix;
    private final int scoreBonus;

    /**
     * Constructor for cleared row result.
     *
     * @param linesRemoved Number of lines cleared
     * @param newMatrix Updated board matrix after clearing
     * @param scoreBonus Score gained from clearing
     */
    public ClearRow(int linesRemoved, int[][] newMatrix, int scoreBonus) {
        this.linesRemoved = linesRemoved;
        this.newMatrix = newMatrix;
        this.scoreBonus = scoreBonus;
    }

    public int getLinesRemoved() {
        return linesRemoved;
    }

    public int[][] getNewMatrix() {
        return MatrixOperations.copy(newMatrix);
    }

    public int getScoreBonus() {
        return scoreBonus;
    }

    // ============================
    // Static utility to clear rows and detect power-ups
    // ============================

    /**
     * Clears full rows on the given board, detects power-ups, and activates them.
     *
     * @param board Board to process
     * @return ClearRow object representing the result
     */
    public static ClearRow processBoard(Board board) {
        List<Integer> fullRows = findFullRows(board);
        int score = 0;

        // Detect and activate power-ups
        for (int row : fullRows) {
            for (int col = 0; col < board.getWidth(); col++) {
                Cell cell = board.getCell(col, row);
                if (cell != null && cell.getPowerUp() != Brick.PowerUpType.NONE) {
                    // Activate the power-up at this location
                    board.activatePowerUp(cell.getPowerUp(), col, row);
                    // Clear the power-up flag so it doesn't trigger again
                    cell.setPowerUp(Brick.PowerUpType.NONE);
                }
            }
        }

        // Perform the actual row clearing (shift rows down)
        int[][] updatedMatrix = performClear(board, fullRows);

        score = fullRows.size() * 100; // Example: 100 points per row

        return new ClearRow(fullRows.size(), updatedMatrix, score);
    }

    /**
     * Finds all full rows on the board.
     *
     * @param board Board to scan
     * @return List of row indices that are full
     */
    private static List<Integer> findFullRows(Board board) {
        List<Integer> fullRows = new ArrayList<>();
        for (int row = 0; row < board.getHeight(); row++) {
            boolean full = true;
            for (int col = 0; col < board.getWidth(); col++) {
                Cell cell = board.getCell(col, row);
                if (cell == null || cell.isEmpty()) {
                    full = false;
                    break;
                }
            }
            if (full) fullRows.add(row);
        }
        return fullRows;
    }

    /**
     * Performs clearing of the specified rows and shifts remaining rows down.
     * Returns the updated board matrix.
     *
     * @param board Board to modify
     * @param rowsToClear List of full rows to clear
     * @return Updated matrix after clearing
     */
    private static int[][] performClear(Board board, List<Integer> rowsToClear) {
        int width = board.getWidth();
        int height = board.getHeight();
        int[][] matrix = board.getMatrixCopy();

        for (int rowIndex : rowsToClear) {
            // Shift all rows above down
            for (int r = rowIndex; r > 0; r--) {
                System.arraycopy(matrix[r - 1], 0, matrix[r], 0, width);
            }
            // Clear top row
            for (int c = 0; c < width; c++) {
                matrix[0][c] = 0;
            }
        }

        return matrix;
    }
}
