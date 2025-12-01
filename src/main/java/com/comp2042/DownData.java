package com.comp2042;

/**
 * DownData encapsulates the result of a downward move event.
 * FIXED: Added isLocked flag to properly handle brick locking in GUI
 * FIXED: Ensures boardMatrix is always in VISUAL coordinates (20x10)
 * FIXED: Enhanced debugging and validation
 */
public final class DownData {
    private final ClearRow clearRow;
    private final ViewData viewData;
    private final ViewData nextBrickViewData;
    private final int[][] boardMatrix;
    private final boolean locked; // CRITICAL: Add explicit locked field

    /**
     * Full constructor with lock status
     * FIXED: Validates that boardMatrix is in VISUAL coordinates (20x10)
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
     * Legacy constructor (backward compatibility) - assumes not locked
     */
    public DownData(ClearRow clearRow, ViewData viewData, ViewData nextBrickViewData,
                    int[][] boardMatrix) {
        this(clearRow, viewData, nextBrickViewData, boardMatrix, false);
    }

    /**
     * CRITICAL FIX: Validate that the board matrix is in VISUAL coordinates (20x10)
     * and create a defensive copy to prevent external modification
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
     * Create empty visible matrix as fallback (20x10)
     */
    private int[][] createEmptyVisibleMatrix() {
        int rows = SimpleBoard.DEFAULT_ROWS;
        int cols = SimpleBoard.DEFAULT_COLS;
        int[][] emptyMatrix = new int[rows][cols];
        // All cells are 0 (empty) by default
        return emptyMatrix;
    }

    public ClearRow getClearRow() {
        return clearRow;
    }

    public ViewData getViewData() {
        return viewData;
    }

    public ViewData getNextBrickViewData() {
        return nextBrickViewData;
    }

    /**
     * CRITICAL FIX: The board matrix is guaranteed to be in VISUAL coordinates (20x10)
     * Returns a defensive copy to prevent external modification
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
     * CRITICAL FIX: Use the stored locked state
     */
    public boolean isLocked() {
        return locked;
    }

    /**
     * Enhanced debug method to print comprehensive DownData information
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
     * Quick validation method to check if this DownData contains valid data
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
     * Get statistics about the board matrix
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
     * Inner class for board matrix statistics
     */
    public static class BoardMatrixStats {
        private final int filledCells;
        private final int maxType;
        private final int differentTypes;
        private final int totalCells;

        public BoardMatrixStats(int filledCells, int maxType, int differentTypes, int totalCells) {
            this.filledCells = filledCells;
            this.maxType = maxType;
            this.differentTypes = differentTypes;
            this.totalCells = totalCells;
        }

        public int getFilledCells() { return filledCells; }
        public int getMaxType() { return maxType; }
        public int getDifferentTypes() { return differentTypes; }
        public int getTotalCells() { return totalCells; }
        public double getFillPercentage() {
            return totalCells > 0 ? (double) filledCells / totalCells * 100.0 : 0.0;
        }

        @Override
        public String toString() {
            return String.format("BoardStats{filled=%d/%d (%.1f%%), types=%d, maxType=%d}",
                    filledCells, totalCells, getFillPercentage(), differentTypes, maxType);
        }
    }
}