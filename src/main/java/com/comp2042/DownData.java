package com.comp2042;

/**
 * Data transfer object containing the complete game state after a brick movement.
 * Used to communicate between game logic and rendering systems.
 * Includes board state, brick positions, cleared rows, and next brick preview.
 */
public final class DownData {
    private final ClearRow clearRow;
    private final ViewData viewData;
    private final ViewData nextBrickViewData;
    private final int[][] boardMatrix;
    private final boolean locked;

    /**
     * Constructs a DownData object with complete game state information.
     *
     * @param clearRow Information about cleared rows (may be null)
     * @param viewData Current brick position and shape data
     * @param nextBrickViewData Next brick preview data
     * @param boardMatrix Current board state matrix (0=empty, 1-7=brick types)
     * @param locked Whether the current brick is locked in place
     */
    public DownData(ClearRow clearRow, ViewData viewData, ViewData nextBrickViewData,
                    int[][] boardMatrix, boolean locked) {
        this.clearRow = clearRow;
        this.viewData = viewData;
        this.nextBrickViewData = nextBrickViewData;
        this.boardMatrix = validateAndCopyBoardMatrix(boardMatrix);
        this.locked = locked;
        debugPrint("CREATED");
    }

    /**
     * Constructs a DownData object with unlocked state (locked=false).
     *
     * @param clearRow Information about cleared rows (may be null)
     * @param viewData Current brick position and shape data
     * @param nextBrickViewData Next brick preview data
     * @param boardMatrix Current board state matrix
     */
    public DownData(ClearRow clearRow, ViewData viewData, ViewData nextBrickViewData,
                    int[][] boardMatrix) {
        this(clearRow, viewData, nextBrickViewData, boardMatrix, false);
    }

    /**
     * Validates and creates a deep copy of the board matrix.
     * Performs sanity checks and creates an empty matrix if input is invalid.
     *
     * @param sourceMatrix The source board matrix to validate and copy
     * @return Validated and copied board matrix
     */
    private int[][] validateAndCopyBoardMatrix(int[][] sourceMatrix) {
        if (sourceMatrix == null) {
            System.out.println("ERROR: DownData received NULL board matrix!");
            return createEmptyVisibleMatrix();
        }

        int expectedRows = SimpleBoard.DEFAULT_ROWS;
        int expectedCols = SimpleBoard.DEFAULT_COLS;

        if (sourceMatrix.length != expectedRows) {
            System.out.println("WARNING: DownData board matrix has " + sourceMatrix.length +
                    " rows, expected " + expectedRows + " (VISUAL coordinates)");
        }

        if (sourceMatrix.length > 0 && sourceMatrix[0].length != expectedCols) {
            System.out.println("WARNING: DownData board matrix has " + sourceMatrix[0].length +
                    " columns, expected " + expectedCols + " (VISUAL coordinates)");
        }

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
     * Creates an empty board matrix with default dimensions.
     *
     * @return Empty 20x10 matrix (standard Tetris board size)
     */
    private int[][] createEmptyVisibleMatrix() {
        int rows = SimpleBoard.DEFAULT_ROWS;
        int cols = SimpleBoard.DEFAULT_COLS;
        int[][] emptyMatrix = new int[rows][cols];
        return emptyMatrix;
    }

    /**
     * Gets the cleared row information.
     *
     * @return ClearRow object, or null if no rows were cleared
     */
    public ClearRow getClearRow() {
        return clearRow;
    }

    /**
     * Gets the current brick view data.
     *
     * @return ViewData for the active brick
     */
    public ViewData getViewData() {
        return viewData;
    }

    /**
     * Gets the next brick preview data.
     *
     * @return ViewData for the next brick
     */
    public ViewData getNextBrickViewData() {
        return nextBrickViewData;
    }

    /**
     * Gets a deep copy of the board matrix.
     *
     * @return Copy of the current board state matrix
     */
    public int[][] getBoardMatrix() {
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
     * Checks if the current brick is locked (cannot move further).
     *
     * @return true if brick is locked, false if still movable
     */
    public boolean isLocked() {
        return locked;
    }

    /**
     * Prints debug information about the current game state.
     * Useful for troubleshooting game logic issues.
     *
     * @param context Debug context message
     */
    public void debugPrint(String context) {
        System.out.println("=== DOWNDATA DEBUG: " + context + " ===");
        System.out.println("IsLocked: " + locked);

        if (boardMatrix != null) {
            System.out.println("Board Matrix Size: " + boardMatrix.length + "x" +
                    (boardMatrix.length > 0 ? boardMatrix[0].length : 0));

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

        if (nextBrickViewData != null) {
            System.out.println("Next Brick Type: " + nextBrickViewData.getBrickType());
        } else {
            System.out.println("Next Brick: NULL");
        }

        if (clearRow != null) {
            System.out.println("ClearRow - Lines Removed: " + clearRow.getLinesRemoved() +
                    ", Rows: " + clearRow.getClearedRows());
        } else {
            System.out.println("ClearRow: NULL (no rows cleared)");
        }

        System.out.println("Coordinate System: " +
                (boardMatrix != null && boardMatrix.length == SimpleBoard.DEFAULT_ROWS ?
                        "VISUAL (20x10) ✓" : "WRONG COORDINATES!"));

        System.out.println("=================================");
    }

    /**
     * Validates the integrity of the DownData object.
     * Checks for null values and correct matrix dimensions.
     *
     * @return true if the DownData is valid, false otherwise
     */
    public boolean isValid() {
        if (boardMatrix == null) {
            System.out.println("DownData INVALID: boardMatrix is null");
            return false;
        }

        if (boardMatrix.length != SimpleBoard.DEFAULT_ROWS) {
            System.out.println("DownData INVALID: board matrix has wrong row count: " +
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
     * Calculates statistics about the board matrix.
     *
     * @return BoardMatrixStats object containing cell counts and type information
     */
    public BoardMatrixStats getBoardMatrixStats() {
        if (boardMatrix == null) {
            return new BoardMatrixStats(0, 0, 0, 0);
        }

        int filledCells = 0;
        int maxType = 0;
        int differentTypes = 0;
        boolean[] typePresent = new boolean[8];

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

        return new BoardMatrixStats(filledCells, maxType, differentTypes,
                boardMatrix.length * (boardMatrix.length > 0 ? boardMatrix[0].length : 0));
    }

    /**
     * Statistical data about the game board matrix.
     * Used for analysis and decision making in game logic.
     */
    public static class BoardMatrixStats {
        private final int filledCells;
        private final int maxType;
        private final int differentTypes;
        private final int totalCells;

        /**
         * Constructs board matrix statistics.
         *
         * @param filledCells Number of non-zero cells
         * @param maxType Highest brick type value found
         * @param differentTypes Number of distinct brick types (1-7)
         * @param totalCells Total number of cells in matrix
         */
        public BoardMatrixStats(int filledCells, int maxType, int differentTypes, int totalCells) {
            this.filledCells = filledCells;
            this.maxType = maxType;
            this.differentTypes = differentTypes;
            this.totalCells = totalCells;
        }

        /**
         * Gets the number of filled/occupied cells.
         *
         * @return Count of occupied cells
         */
        public int getFilledCells() { return filledCells; }

        /**
         * Gets the maximum brick type value present.
         *
         * @return Highest type ID found on board
         */
        public int getMaxType() { return maxType; }

        /**
         * Gets the count of different brick types.
         *
         * @return Number of unique brick types present
         */
        public int getDifferentTypes() { return differentTypes; }

        /**
         * Gets the total number of cells on the board.
         *
         * @return Total cells (rows × columns)
         */
        public int getTotalCells() { return totalCells; }

        /**
         * Calculates the fill percentage of the board.
         *
         * @return Percentage of cells that are filled (0-100)
         */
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