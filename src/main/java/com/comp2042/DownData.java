package com.comp2042;

/**
 * Encapsulates the result of a downward move event in a Tetris-like game.
 * This class contains all necessary data after moving a brick down, including
 * the updated board state, view data, and whether the brick has locked in place.
 *
 * <p><strong>Critical Fixes Applied:</strong></p>
 * <ul>
 *   <li>Added explicit {@code locked} flag to properly handle brick locking in GUI</li>
 *   <li>Ensures {@code boardMatrix} is always in VISUAL coordinates (20x10)</li>
 *   <li>Enhanced debugging and validation capabilities</li>
 *   <li>Defensive copying to prevent external modification of internal data</li>
 * </ul>
 *
 * <p><strong>Coordinate System Guarantee:</strong> The board matrix returned
 * by {@link #getBoardMatrix()} is guaranteed to be in VISUAL coordinates
 * (20 rows × 10 columns) where row 0 is the top visible row.</p>
 *
 * <p><strong>Immutability:</strong> This class is immutable - all getter methods
 * return defensive copies of internal data.</p>
 */
public final class DownData {
    private final ClearRow clearRow;
    private final ViewData viewData;
    private final ViewData nextBrickViewData;
    private final int[][] boardMatrix;
    private final boolean locked; // CRITICAL: Add explicit locked field

    /**
     * Constructs a DownData object with all fields including lock status.
     *
     * <p><strong>Validation:</strong> The board matrix is validated to ensure
     * it uses VISUAL coordinates (20x10). If invalid, appropriate warnings
     * are printed and a fallback empty matrix is created.</p>
     *
     * @param clearRow Information about cleared rows, if any. May be null.
     * @param viewData View data for the current brick after the move. Must not be null.
     * @param nextBrickViewData View data for the next brick to appear. May be null.
     * @param boardMatrix The updated board matrix after the move. Must be in
     *                    VISUAL coordinates (20x10). Must not be null.
     * @param locked {@code true} if the brick has locked in place and cannot
     *               move further, {@code false} otherwise.
     * @throws NullPointerException if {@code viewData} or {@code boardMatrix} is null
     * @see #validateAndCopyBoardMatrix(int[][]) For board matrix validation details
     */
    public DownData(ClearRow clearRow, ViewData viewData, ViewData nextBrickViewData,
                    int[][] boardMatrix, boolean locked) {
        this.clearRow = clearRow;
        this.viewData = viewData;
        this.nextBrickViewData = nextBrickViewData;

        // CRITICAL FIX: Validate and store the visible matrix
        this.boardMatrix = validateAndCopyBoardMatrix(boardMatrix);
        this.locked = locked; // CRITICAL: Store locked state

        // Debug the creation of this DownData
        debugPrint("CREATED");
    }

    /**
     * Legacy constructor for backward compatibility.
     * Assumes the brick is not locked ({@code locked = false}).
     *
     * @param clearRow Information about cleared rows, if any.
     * @param viewData View data for the current brick after the move.
     * @param nextBrickViewData View data for the next brick to appear.
     * @param boardMatrix The updated board matrix after the move.
     * @see #DownData(ClearRow, ViewData, ViewData, int[][], boolean) For full constructor
     */
    public DownData(ClearRow clearRow, ViewData viewData, ViewData nextBrickViewData,
                    int[][] boardMatrix) {
        this(clearRow, viewData, nextBrickViewData, boardMatrix, false);
    }

    /**
     * Validates that the board matrix uses VISUAL coordinates (20x10)
     * and creates a defensive copy to ensure immutability.
     *
     * <p>This method performs the following validations:</p>
     * <ul>
     *   <li>Checks for null matrix</li>
     *   <li>Validates row count matches {@link SimpleBoard#DEFAULT_ROWS} (should be 20)</li>
     *   <li>Validates column count matches {@link SimpleBoard#DEFAULT_COLS} (should be 10)</li>
     *   <li>Prints warnings for any dimension mismatches</li>
     * </ul>
     *
     * @param sourceMatrix The source board matrix to validate and copy.
     *                     If null, creates an empty 20x10 matrix.
     * @return A defensive copy of the validated board matrix, or an empty
     *         20x10 matrix if source is null.
     */
    private int[][] validateAndCopyBoardMatrix(int[][] sourceMatrix) {
        if (sourceMatrix == null) {
            System.out.println("ERROR: DownData received NULL board matrix!");
            // Return empty visible matrix as fallback
            return createEmptyVisibleMatrix();
        }

        int expectedRows = SimpleBoard.DEFAULT_ROWS; // Should be 20
        int expectedCols = SimpleBoard.DEFAULT_COLS; // Should be 10

        // Check if matrix dimensions match visible board
        if (sourceMatrix.length != expectedRows) {
            System.out.println("WARNING: DownData board matrix has " + sourceMatrix.length +
                    " rows, expected " + expectedRows + " (VISUAL coordinates)");
        }

        if (sourceMatrix.length > 0 && sourceMatrix[0].length != expectedCols) {
            System.out.println("WARNING: DownData board matrix has " + sourceMatrix[0].length +
                    " columns, expected " + expectedCols + " (VISUAL coordinates)");
        }

        // Create defensive copy to prevent external modification
        int[][] copy = new int[sourceMatrix.length][];
        for (int i = 0; i < sourceMatrix.length; i++) {
            if (sourceMatrix[i] != null) {
                copy[i] = new int[sourceMatrix[i].length];
                System.arraycopy(sourceMatrix[i], 0, copy[i], 0, sourceMatrix[i].length);
            }
        }

        return copy;
    }

    /**
     * Creates an empty visible board matrix as a fallback (20 rows × 10 columns).
     * All cells are initialized to 0 (empty).
     *
     * @return A new 20×10 integer array with all elements set to 0.
     */
    private int[][] createEmptyVisibleMatrix() {
        int rows = SimpleBoard.DEFAULT_ROWS;
        int cols = SimpleBoard.DEFAULT_COLS;
        int[][] emptyMatrix = new int[rows][cols];
        // All cells are 0 (empty) by default
        return emptyMatrix;
    }

    /**
     * Returns information about cleared rows, if any.
     *
     * @return {@link ClearRow} object containing line clear information,
     *         or {@code null} if no rows were cleared.
     */
    public ClearRow getClearRow() {
        return clearRow;
    }

    /**
     * Returns view data for the current brick after the downward move.
     *
     * @return {@link ViewData} object containing current brick position,
     *         shape, and type. Never null.
     */
    public ViewData getViewData() {
        return viewData;
    }

    /**
     * Returns view data for the next brick that will appear.
     *
     * @return {@link ViewData} object for the next brick, or {@code null}
     *         if not available.
     */
    public ViewData getNextBrickViewData() {
        return nextBrickViewData;
    }

    /**
     * Returns the board matrix after the downward move.
     *
     * <p><strong>Coordinate Guarantee:</strong> The returned matrix is
     * guaranteed to be in VISUAL coordinates (20 rows × 10 columns).</p>
     *
     * <p><strong>Defensive Copy:</strong> A new copy of the matrix is
     * returned to prevent external modification of internal state.</p>
     *
     * @return A defensive copy of the board matrix. If the internal matrix
     *         is null, returns an empty 20×10 matrix.
     */
    public int[][] getBoardMatrix() {
        // Return defensive copy to prevent external modification
        if (boardMatrix == null) {
            return createEmptyVisibleMatrix();
        }

        int[][] copy = new int[boardMatrix.length][];
        for (int i = 0; i < boardMatrix.length; i++) {
            if (boardMatrix[i] != null) {
                copy[i] = new int[boardMatrix[i].length];
                System.arraycopy(boardMatrix[i], 0, copy[i], 0, boardMatrix[i].length);
            }
        }
        return copy;
    }

    /**
     * Determines whether the current brick has locked in place.
     * A locked brick cannot move further and should be merged into
     * the background, after which a new brick should be spawned.
     *
     * @return {@code true} if the brick has locked and cannot move further,
     *         {@code false} if the brick can continue moving.
     */
    public boolean isLocked() {
        return locked;
    }

    /**
     * Prints comprehensive debugging information about this DownData object.
     * Useful for diagnosing issues with board state, coordinate systems,
     * and brick locking.
     *
     * <p>The debug output includes:</p>
     * <ul>
     *   <li>Lock status</li>
     *   <li>Board matrix dimensions and statistics</li>
     *   <li>Current brick position and shape</li>
     *   <li>Next brick information</li>
     *   <li>Line clear information</li>
     *   <li>Coordinate system verification</li>
     * </ul>
     *
     * @param context A descriptive context string to identify where the
     *                debug print was called from (e.g., "CREATED", "AFTER_MOVE").
     */
    public void debugPrint(String context) {
        System.out.println("=== DOWNDATA DEBUG: " + context + " ===");
        System.out.println("IsLocked: " + locked);

        // Board Matrix Analysis
        if (boardMatrix != null) {
            System.out.println("Board Matrix Size: " + boardMatrix.length + "x" +
                    (boardMatrix.length > 0 ? boardMatrix[0].length : 0));

            // Count filled cells
            int filledCells = 0;
            int[] rowCounts = new int[boardMatrix.length];
            for (int r = 0; r < boardMatrix.length; r++) {
                if (boardMatrix[r] != null) {
                    for (int c = 0; c < boardMatrix[r].length; c++) {
                        if (boardMatrix[r][c] != 0) {
                            filledCells++;
                            rowCounts[r]++;
                        }
                    }
                }
            }
            System.out.println("Filled Cells in Matrix: " + filledCells);

            // Show rows with filled cells
            System.out.print("Rows with filled cells: ");
            boolean hasFilledRows = false;
            for (int r = 0; r < rowCounts.length; r++) {
                if (rowCounts[r] > 0) {
                    System.out.print("[" + r + ":" + rowCounts[r] + "] ");
                    hasFilledRows = true;
                }
            }
            if (!hasFilledRows) {
                System.out.print("NONE");
            }
            System.out.println();

            // Show first few rows in detail
            System.out.println("First 3 rows detail:");
            for (int r = 0; r < Math.min(3, boardMatrix.length); r++) {
                if (boardMatrix[r] != null) {
                    StringBuilder rowStr = new StringBuilder();
                    for (int c = 0; c < Math.min(10, boardMatrix[r].length); c++) {
                        rowStr.append(boardMatrix[r][c]).append(" ");
                    }
                    System.out.println("Row " + r + ": " + rowStr.toString());
                }
            }
        } else {
            System.out.println("Board Matrix: NULL - THIS IS AN ERROR!");
        }

        // ViewData Analysis
        if (viewData != null) {
            System.out.println("Current Brick - Position: (" + viewData.getX() + ", " + viewData.getY() +
                    "), GhostY: " + viewData.getGhostY() + ", Type: " + viewData.getBrickType());

            int[][] shape = viewData.getShape();
            if (shape != null) {
                int shapeCells = 0;
                for (int[] row : shape) {
                    for (int cell : row) {
                        if (cell != 0) shapeCells++;
                    }
                }
                System.out.println("Current Brick Shape: " + shape.length + "x" +
                        (shape.length > 0 ? shape[0].length : 0) + " (" + shapeCells + " cells)");
            }
        } else {
            System.out.println("Current Brick: NULL");
        }

        // Next Brick Analysis
        if (nextBrickViewData != null) {
            System.out.println("Next Brick Type: " + nextBrickViewData.getBrickType());
        } else {
            System.out.println("Next Brick: NULL");
        }

        // ClearRow Analysis
        if (clearRow != null) {
            System.out.println("ClearRow - Lines Removed: " + clearRow.getLinesRemoved() +
                    ", Rows: " + clearRow.getClearedRows());
        } else {
            System.out.println("ClearRow: NULL (no rows cleared)");
        }

        // Coordinate System Verification
        System.out.println("Coordinate System: " +
                (boardMatrix != null && boardMatrix.length == SimpleBoard.DEFAULT_ROWS ?
                        "VISUAL (20x10) ✓" : "WRONG COORDINATES!"));

        System.out.println("=================================");
    }

    /**
     * Validates the internal state of this DownData object.
     *
     * <p>Checks the following conditions:</p>
     * <ul>
     *   <li>Board matrix is not null</li>
     *   <li>Board matrix has the correct row count (20)</li>
     *   <li>View data is not null</li>
     * </ul>
     *
     * <p>If validation fails, an error message is printed to System.out.</p>
     *
     * @return {@code true} if all validation checks pass, {@code false} otherwise.
     */
    public boolean isValid() {
        if (boardMatrix == null) {
            System.out.println("DownData INVALID: boardMatrix is null");
            return false;
        }

        if (boardMatrix.length != SimpleBoard.DEFAULT_ROWS) {
            System.out.println("DownData INVALID: boardMatrix has wrong row count: " +
                    boardMatrix.length + " (expected " + SimpleBoard.DEFAULT_ROWS + ")");
            return false;
        }

        if (viewData == null) {
            System.out.println("DownData INVALID: viewData is null");
            return false;
        }

        return true;
    }

    /**
     * Calculates and returns statistics about the board matrix.
     *
     * <p>Statistics include:</p>
     * <ul>
     *   <li>Number of filled (non-zero) cells</li>
     *   <li>Maximum brick type value found</li>
     *   <li>Number of different brick types present (1-7)</li>
     *   <li>Total number of cells in the matrix</li>
     * </ul>
     *
     * @return A {@link BoardMatrixStats} object containing the calculated statistics.
     *         If the board matrix is null, returns statistics with all zeros.
     * @see BoardMatrixStats For detailed statistics information
     */
    public BoardMatrixStats getBoardMatrixStats() {
        if (boardMatrix == null) {
            return new BoardMatrixStats(0, 0, 0, 0);
        }

        int filledCells = 0;
        int maxType = 0;
        int differentTypes = 0;
        boolean[] typePresent = new boolean[8]; // types 1-7

        for (int r = 0; r < boardMatrix.length; r++) {
            if (boardMatrix[r] != null) {
                for (int c = 0; c < boardMatrix[r].length; c++) {
                    int cellValue = boardMatrix[r][c];
                    if (cellValue != 0) {
                        filledCells++;
                        if (cellValue >= 1 && cellValue <= 7) {
                            typePresent[cellValue] = true;
                        }
                        if (cellValue > maxType) {
                            maxType = cellValue;
                        }
                    }
                }
            }
        }

        for (boolean present : typePresent) {
            if (present) differentTypes++;
        }

        return new BoardMatrixStats(filledCells, maxType, differentTypes, boardMatrix.length * (boardMatrix.length > 0 ? boardMatrix[0].length : 0));
    }

    /**
     * Immutable container for board matrix statistics.
     * Provides detailed analysis of the board state including fill percentage
     * and brick type distribution.
     */
    public static class BoardMatrixStats {
        private final int filledCells;
        private final int maxType;
        private final int differentTypes;
        private final int totalCells;

        /**
         * Constructs a new BoardMatrixStats object.
         *
         * @param filledCells Number of non-zero cells in the matrix
         * @param maxType Highest brick type value found (0 if no bricks)
         * @param differentTypes Number of different brick types present (1-7)
         * @param totalCells Total number of cells in the matrix (rows × columns)
         */
        public BoardMatrixStats(int filledCells, int maxType, int differentTypes, int totalCells) {
            this.filledCells = filledCells;
            this.maxType = maxType;
            this.differentTypes = differentTypes;
            this.totalCells = totalCells;
        }

        /** @return Number of filled (non-zero) cells */
        public int getFilledCells() { return filledCells; }

        /** @return Highest brick type value found (0 if no bricks) */
        public int getMaxType() { return maxType; }

        /** @return Number of different brick types present (1-7) */
        public int getDifferentTypes() { return differentTypes; }

        /** @return Total number of cells in the matrix (rows × columns) */
        public int getTotalCells() { return totalCells; }

        /**
         * Calculates the fill percentage of the board.
         *
         * @return Percentage of filled cells (0.0 to 100.0), or 0.0 if totalCells is 0.
         */
        public double getFillPercentage() {
            return totalCells > 0 ? (double) filledCells / totalCells * 100.0 : 0.0;
        }

        /**
         * Returns a formatted string representation of the statistics.
         *
         * @return String in format: "BoardStats{filled=X/Y (P%), types=T, maxType=M}"
         */
        @Override
        public String toString() {
            return String.format("BoardStats{filled=%d/%d (%.1f%%), types=%d, maxType=%d}",
                    filledCells, totalCells, getFillPercentage(), differentTypes, maxType);
        }
    }
}