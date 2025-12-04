package com.comp2042;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Utility class providing essential Tetris matrix operations.
 *
 * <p>This class contains static methods for performing core Tetris game logic
 * operations on 2D integer matrices representing game boards and bricks.
 * All methods are stateless and thread-safe.</p>
 *
 * <p><strong>Core Functionality:</strong></p>
 * <ul>
 *   <li><strong>Collision Detection:</strong> Check if bricks intersect with the board</li>
 *   <li><strong>Brick Merging:</strong> Combine brick matrices with board matrices</li>
 *   <li><strong>Row Clearing:</strong> Detect and remove completed rows</li>
 *   <li><strong>Matrix Utilities:</strong> Deep copying and bounds checking</li>
 * </ul>
 *
 * <p><strong>Matrix Representation:</strong></p>
 * <ul>
 *   <li>0 represents an empty cell</li>
 *   <li>Positive integers (1-8) represent different brick types/colors</li>
 *   <li>Matrices are row-major: {@code matrix[row][column]}</li>
 *   <li>Origin (0,0) is typically top-left of the board</li>
 * </ul>
 *
 * <p><strong>Design Principles:</strong></p>
 * <ul>
 *   <li>All methods are static and stateless</li>
 *   <li>Input matrices are never modified; new matrices are returned</li>
 *   <li>Extensive bounds checking prevents array index exceptions</li>
 *   <li>Utility class pattern prevents instantiation</li>
 * </ul>
 *
 * <p><strong>Thread Safety:</strong> This class is thread-safe as it contains
 * only static methods with no shared mutable state.</p>
 *
 * @see ClearRow For row clearing result representation
 * @version 1.0
 * @since 2024
 */
public final class MatrixOperations {

    /**
     * Private constructor to prevent instantiation.
     * This is a utility class containing only static methods.
     */
    private MatrixOperations() {}

    // ==================== COLLISION DETECTION ====================

    /**
     * Checks if a brick intersects with the board at a specified position.
     *
     * <p>Determines whether placing a brick at position (x, y) would cause a
     * collision with existing board content or go out of bounds. The method
     * iterates through all non-zero cells in the brick matrix and checks
     * corresponding positions in the board matrix.</p>
     *
     * <p><strong>Collision Conditions:</strong></p>
     * <ul>
     *   <li>Brick cell is non-zero AND board cell is non-zero (overlap)</li>
     *   <li>Brick cell is non-zero AND position is out of board bounds</li>
     * </ul>
     *
     * <p><strong>Coordinate System:</strong></p>
     * <ul>
     *   <li>x: Horizontal position (columns, 0 = leftmost)</li>
     *   <li>y: Vertical position (rows, 0 = topmost)</li>
     *   <li>Brick coordinates are relative to its top-left corner</li>
     * </ul>
     *
     * @param matrix The board matrix to check against. Must not be null and
     *               must be a rectangular 2D array.
     * @param brick The brick matrix to check. Must not be null. Only non-zero
     *              cells are considered for collision detection.
     * @param x The horizontal position to place the brick's left edge.
     * @param y The vertical position to place the brick's top edge.
     * @return {@code true} if the brick would intersect with the board or go
     *         out of bounds at the specified position, {@code false} otherwise.
     *
     * @throws NullPointerException if {@code matrix} or {@code brick} is null
     * @throws ArrayIndexOutOfBoundsException if {@code matrix} is not rectangular
     *         or has inconsistent row lengths
     *
     * @see #isOutOfBound(int[][], int, int) For bounds checking logic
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
     * Checks if a coordinate is outside the bounds of a matrix.
     *
     * <p>Determines whether the given (x, y) coordinate falls within the valid
     * index range of the specified matrix. The matrix is assumed to be
     * rectangular (all rows have the same length).</p>
     *
     * <p><strong>Boundary Conditions:</strong></p>
     * <ul>
     *   <li>x < 0: Left of matrix</li>
     *   <li>y < 0: Above matrix</li>
     *   <li>y ≥ matrix.length: Below matrix</li>
     *   <li>x ≥ matrix[0].length: Right of matrix</li>
     * </ul>
     *
     * @param matrix The matrix to check bounds against. Must not be null and
     *               must have at least one row.
     * @param x The column index to check (horizontal coordinate).
     * @param y The row index to check (vertical coordinate).
     * @return {@code true} if the coordinate is outside the matrix bounds,
     *         {@code false} if it's within bounds.
     *
     * @throws NullPointerException if {@code matrix} is null
     * @throws ArrayIndexOutOfBoundsException if {@code matrix} is empty
     *         (has no rows)
     */
    private static boolean isOutOfBound(int[][] matrix, int x, int y) {
        return x < 0 || y < 0 || y >= matrix.length || x >= matrix[0].length;
    }

    // ==================== MATRIX MANIPULATION ====================

    /**
     * Creates a deep copy of a 2D integer matrix.
     *
     * <p>Produces a new matrix with the same dimensions and values as the
     * original. The copy is completely independent; modifications to the
     * returned matrix will not affect the original, and vice versa.</p>
     *
     * <p><strong>Implementation Details:</strong></p>
     * <ul>
     *   <li>Creates new array for each row</li>
     *   <li>Uses {@link System#arraycopy(Object, int, Object, int, int)} for
     *       efficient row copying</li>
     *   <li>Handles jagged arrays (rows of different lengths)</li>
     *   <li>Preserves null rows if present in original</li>
     * </ul>
     *
     * @param original The matrix to copy. May be null, in which case null is returned.
     * @return A deep copy of the original matrix, or null if original was null.
     *         The returned matrix has the same dimensions and values as the original.
     *
     * @see #deepCopyList(List) For copying lists of matrices
     */
    public static int[][] copy(int[][] original) {
        // Handle null input
        if (original == null) {
            return null;
        }

        int[][] result = new int[original.length][];
        for (int i = 0; i < original.length; i++) {
            // Handle null rows
            if (original[i] != null) {
                result[i] = new int[original[i].length];
                System.arraycopy(original[i], 0, result[i], 0, original[i].length);
            }
            // If original[i] is null, result[i] remains null
        }
        return result;
    }

    /**
     * Merges a brick matrix into a board matrix at a specified position.
     *
     * <p>Creates a new board matrix by copying the original board and then
     * overlaying non-zero cells from the brick matrix at position (x, y).
     * Brick cells with value 0 (empty) do not affect the board.</p>
     *
     * <p><strong>Merging Rules:</strong></p>
     * <ol>
     *   <li>Create a deep copy of the board matrix</li>
     *   <li>For each non-zero cell in the brick matrix:</li>
     *   <ol type="a">
     *     <li>Calculate corresponding board position: (x + brickCol, y + brickRow)</li>
     *     <li>If position is within board bounds, set board cell to brick cell value</li>
     *     <li>If position is out of bounds, skip that cell (no effect)</li>
     *   </ol>
     *   <li>Return the modified copy</li>
     * </ol>
     *
     * <p><strong>Note:</strong> This method does not check for collisions before
     * merging. Use {@link #intersect(int[][], int[][], int, int)} first to
     * ensure valid placement.</p>
     *
     * @param board The original board matrix. Must not be null and must be rectangular.
     * @param brick The brick matrix to merge. Must not be null.
     * @param x The horizontal position for the brick's left edge.
     * @param y The vertical position for the brick's top edge.
     * @return A new board matrix with the brick merged at the specified position.
     *         Returns a deep copy of the board if brick is completely out of bounds.
     *
     * @throws NullPointerException if {@code board} or {@code brick} is null
     * @throws ArrayIndexOutOfBoundsException if {@code board} is not rectangular
     *
     * @see #intersect(int[][], int[][], int, int) For collision detection before merging
     * @see #copy(int[][]) For the deep copy implementation
     */
    public static int[][] merge(int[][] board, int[][] brick, int x, int y) {
        // Create a deep copy of the board to avoid modifying the original
        int[][] merged = copy(board);

        // Iterate through all brick cells
        for (int i = 0; i < brick.length; i++) {
            for (int j = 0; j < brick[i].length; j++) {
                int boardX = x + j;
                int boardY = y + i;

                // Skip if position is out of bounds
                if (boardY < 0 || boardY >= merged.length) continue;
                if (boardX < 0 || boardX >= merged[0].length) continue;

                // Only overwrite board cell if brick cell is non-zero
                if (brick[i][j] != 0) {
                    merged[boardY][boardX] = brick[i][j];
                }
            }
        }

        return merged;
    }

    // ==================== ROW CLEARING ====================

    /**
     * Checks for and removes completed rows from a board matrix.
     *
     * <p>Identifies rows where all cells are non-zero (complete rows), removes them,
     * shifts remaining rows down to fill the gaps, and returns information about
     * the clearing operation including score bonus.</p>
     *
     * <p><strong>Clearing Process:</strong></p>
     * <ol>
     *   <li>Identify complete rows (all cells ≠ 0)</li>
     *   <li>Remove complete rows from the matrix</li>
     *   <li>Shift remaining rows down to fill the bottom</li>
     *   <li>Add empty rows at the top to maintain matrix height</li>
     *   <li>Calculate score bonus based on number of cleared rows</li>
     * </ol>
     *
     * <p><strong>Scoring Formula:</strong> 50 × (lines²)</p>
     * <ul>
     *   <li>1 line: 50 × 1² = 50 points</li>
     *   <li>2 lines: 50 × 2² = 200 points</li>
     *   <li>3 lines: 50 × 3² = 450 points</li>
     *   <li>4 lines (Tetris): 50 × 4² = 800 points</li>
     * </ul>
     *
     * <p><strong>Performance:</strong> O(rows × columns) time complexity.
     * Uses a {@link Deque} for efficient row removal and shifting.</p>
     *
     * @param matrix The board matrix to check and clear. Must not be null and
     *               must be rectangular with at least one row.
     * @return A {@link ClearRow} object containing:
     *         <ul>
     *           <li>Number of rows cleared</li>
     *           <li>Updated matrix with rows removed and shifted</li>
     *           <li>Score bonus calculated using the lines² formula</li>
     *           <li>List of cleared row indices (top to bottom)</li>
     *         </ul>
     *         Returns a {@code ClearRow} with 0 cleared rows if no rows are complete.
     *
     * @throws NullPointerException if {@code matrix} is null
     * @throws IllegalArgumentException if {@code matrix} is empty or jagged
     *
     * @see ClearRow For detailed result information
     */
    public static ClearRow checkRemoving(final int[][] matrix) {
        // Validate input matrix has at least one row
        if (matrix.length == 0) {
            throw new IllegalArgumentException("Matrix must have at least one row");
        }

        int rows = matrix.length;
        int cols = matrix[0].length;

        // Validate matrix is rectangular
        for (int i = 1; i < rows; i++) {
            if (matrix[i].length != cols) {
                throw new IllegalArgumentException("Matrix must be rectangular (all rows same length)");
            }
        }

        // Temporary matrix for building the cleared result
        int[][] tmp = new int[rows][cols];

        // Deque for efficient row manipulation (FIFO for incomplete rows)
        Deque<int[]> newRows = new ArrayDeque<>();

        // Track which rows were cleared
        List<Integer> clearedRows = new ArrayList<>();

        // Check each row for completeness
        for (int i = 0; i < rows; i++) {
            boolean fullRow = true;
            int[] copyRow = new int[cols];

            // Copy row and check if all cells are non-zero
            for (int j = 0; j < cols; j++) {
                copyRow[j] = matrix[i][j];
                if (matrix[i][j] == 0) {
                    fullRow = false;
                    // Continue copying even if row is incomplete
                }
            }

            if (fullRow) {
                // Row is complete - mark for clearing
                clearedRows.add(i);
            } else {
                // Row is incomplete - keep it
                newRows.add(copyRow);
            }
        }

        // Fill matrix from bottom to top with remaining rows
        for (int i = rows - 1; i >= 0; i--) {
            int[] row = newRows.pollLast();
            // If we've run out of rows, fill with empty row (all zeros)
            tmp[i] = row != null ? row : new int[cols];
        }

        // Calculate score bonus: 50 × (number of lines)²
        int linesCleared = clearedRows.size();
        int scoreBonus = 50 * linesCleared * linesCleared;

        // Return comprehensive clearing information
        return new ClearRow(linesCleared, tmp, scoreBonus, clearedRows);
    }

    // ==================== COLLECTION UTILITIES ====================

    /**
     * Creates a deep copy of a list of 2D integer matrices.
     *
     * <p>Produces a new list where each matrix is deeply copied using
     * {@link #copy(int[][])}. The returned list is completely independent
     * of the original; modifications to either list or its matrices will
     * not affect the other.</p>
     *
     * <p><strong>Features:</strong></p>
     * <ul>
     *   <li>Preserves list order</li>
     *   <li>Handles null elements (copied as null)</li>
     *   <li>Returns an empty list if input is null</li>
     *   <li>Uses Java Streams for concise implementation</li>
     * </ul>
     *
     * @param list The list of matrices to copy. May be null.
     * @return A new list containing deep copies of all matrices in the original list.
     *         Returns an empty list if input is null.
     *
     * @see #copy(int[][]) For individual matrix copying
     */
    public static List<int[][]> deepCopyList(List<int[][]> list) {
        // Handle null input
        if (list == null) {
            return new ArrayList<>();
        }

        // Use Java Streams to create deep copies of all matrices
        return list.stream()
                .map(MatrixOperations::copy)
                .collect(Collectors.toList());
    }
}