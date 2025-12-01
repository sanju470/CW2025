package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javafx.scene.paint.Color;
import com.comp2042.logic.bricks.BrickRotator;

/**
 * SimpleBoard: Represents the Tetris board and manages pieces, collisions, and row clearing.
 * Coordinate system alignment - all coordinates use visual space
 */
public class SimpleBoard implements Board {

    public static final int DEFAULT_ROWS = 20;
    public static final int DEFAULT_COLS = 10;
    public static final int HIDDEN_ROWS = 4; // Rows hidden above the visible board

    private final int rows;
    private final int cols;

    /** Each cell stores occupancy and typeId for landed pieces */
    public static class Cell {
        public boolean occupied = false;
        public int typeId = 0; // This stores the brick type for color mapping

        public Cell() {}

        public Cell(boolean occupied, int typeId) {
            this.occupied = occupied;
            this.typeId = typeId;
        }

        public Cell copy() {
            return new Cell(occupied, typeId);
        }
    }

    private Cell[][] grid;
    private BrickRotator currentBrick;
    private BrickRotator nextBrick;
    private Point currentOffset;

    private final Score score;
    private final Random random;

    private boolean gameActive = true;

    // -------------------------------
    // Constructors
    // -------------------------------
    public SimpleBoard() {
        this(DEFAULT_ROWS, DEFAULT_COLS);
    }

    public SimpleBoard(int rows, int cols) {
        this.rows = rows;
        this.cols = cols;

        grid = new Cell[rows + HIDDEN_ROWS][cols];
        for (int r = 0; r < grid.length; r++) {
            for (int c = 0; c < cols; c++) {
                grid[r][c] = new Cell();
            }
        }

        random = new Random();
        score = new Score();

        nextBrick = createRandomBrickRotator();
        spawnNextBrick();
    }

    // ============================
    // Board Interface Implementation
    // ============================

    /**
     * Get the current board matrix for rendering
     * Returns a 2D array where 0 = empty, 1-7 = brick types
     */
    @Override
    public int[][] getBoardMatrix() {
        int[][] result = new int[grid.length][cols];

        for (int r = 0; r < grid.length; r++) {
            for (int c = 0; c < cols; c++) {
                result[r][c] = grid[r][c].occupied ? grid[r][c].typeId : 0;
            }
        }

        return result;
    }

    /**
     * Get the visible board matrix (excluding hidden rows)
     * This returns a 20x10 matrix where index [0][0] corresponds to the TOP VISIBLE ROW
     */
    public int[][] getVisibleBoardMatrix() {
        int visibleRows = DEFAULT_ROWS; // Always 20 visible rows
        int[][] result = new int[visibleRows][cols];

        for (int visibleRow = 0; visibleRow < visibleRows; visibleRow++) {
            for (int col = 0; col < cols; col++) {
                int logicalRow = visibleRow + HIDDEN_ROWS; // Convert to logical grid row
                if (logicalRow < grid.length) {
                    result[visibleRow][col] = grid[logicalRow][col].occupied ? grid[logicalRow][col].typeId : 0;
                } else {
                    result[visibleRow][col] = 0; // Safety fallback
                }
            }
        }

        return result;
    }

    /**
     * Get board width (columns)
     */
    @Override
    public int getWidth() {
        return cols;
    }

    /**
     * Get board height (visible rows)
     */
    @Override
    public int getHeight() {
        return rows;
    }

    /**
     * Check if a specific cell is empty
     */
    @Override
    public boolean isCellEmpty(int row, int col) {
        int realRow = row + HIDDEN_ROWS;
        return !grid[realRow][col].occupied;
    }

    /**
     * Check if brick can move
     */
    @Override
    public boolean canMove(BrickRotator brick, int dx, int dy) {
        return !isColliding(currentOffset.x + dx, currentOffset.y + dy, brick.getCurrentShape());
    }

    /**
     * Clear method responsibility - only merge, no timing
     */
    @Override
    public void mergeBrickToBackground() {
        lockPiece();
    }

    /**
     * Clear method responsibility - only spawn, no timing
     */
    @Override
    public boolean createNewBrick() {
        return spawnNextBrick();
    }

    /**
     * Add brick to board
     */
    @Override
    public void addBrickToBoard(BrickRotator brick) {
        // This method is for external brick addition
        // For normal gameplay, use mergeBrickToBackground()
        lockPiece();
    }

    /**
     * Clear rows
     */
    @Override
    public ClearRow clearRows() {
        int cleared = 0;
        List<Integer> clearedRows = new ArrayList<>();

        for (int r = grid.length - 1; r >= 0; r--) {
            if (isRowFull(r)) {
                removeRow(r);
                cleared++;
                clearedRows.add(r);
                r++; // recheck this row after shifting
            }
        }

        if (cleared > 0) {
            score.addLines(cleared);
        }

        // Return the visible matrix for GUI rendering
        return new ClearRow(cleared, getVisibleBoardMatrix(), score.getScore(), clearedRows);
    }

    /**
     * Get score
     */
    @Override
    public Score getScore() {
        return score;
    }

    /**
     * Start new game
     */
    @Override
    public void newGame() {
        grid = new Cell[rows + HIDDEN_ROWS][cols];
        for (int r = 0; r < grid.length; r++) {
            for (int c = 0; c < cols; c++) {
                grid[r][c] = new Cell();
            }
        }

        score.reset();
        nextBrick = createRandomBrickRotator();
        spawnNextBrick();
        gameActive = true;
    }

    /**
     * Get view data for current brick with VISUAL coordinates
     * The Y coordinate returned here should be in VISUAL space (0-19)
     */
    @Override
    public ViewData getViewData() {
        // Convert logical Y to visual Y for rendering
        int visualY = currentOffset.y - HIDDEN_ROWS;

        // Calculate ghost position in visual space
        int ghostVisualY = calculateGhostY() - HIDDEN_ROWS;

        return new ViewData(
                currentBrick.getCurrentShape(),
                currentOffset.x, // X stays the same (columns)
                Math.max(0, visualY), // Ensure visual Y is never negative
                Math.max(0, ghostVisualY), // Ensure ghost Y is never negative
                currentBrick.getBrickType(),
                false // Current brick is not locked yet
        );
    }

    /**
     * Get view data for next brick
     */
    @Override
    public ViewData getNextBrickViewData() {
        return new ViewData(
                nextBrick.getCurrentShape(),
                0, 0, 0,
                nextBrick.getBrickType(),
                false
        );
    }

    // ============================
    // GameController handles all timing logic
    // ============================

    /**
     * Hard drop implementation without timing logic
     */
    public boolean hardDrop() {
        if (!gameActive) return false;

        int dropDistance = 0;
        int maxSafeDrop = getHeight() + HIDDEN_ROWS;

        while (dropDistance < maxSafeDrop && moveBrickDown()) {
            dropDistance++;
        }

        return dropDistance > 0;
    }

    // ============================
    // Additional Board Operations
    // ============================

    /**
     * Update board matrix from external source (for synchronization)
     */
    public void updateBoardMatrix(int[][] newMatrix) {
        if (newMatrix == null || newMatrix.length != grid.length) {
            return;
        }

        for (int r = 0; r < grid.length; r++) {
            for (int c = 0; c < cols; c++) {
                int newTypeId = newMatrix[r][c];
                boolean newOccupied = newTypeId != 0;

                if (grid[r][c].occupied != newOccupied || grid[r][c].typeId != newTypeId) {
                    grid[r][c].occupied = newOccupied;
                    grid[r][c].typeId = newTypeId;
                }
            }
        }
    }

    /**
     * Clear the entire board matrix
     */
    public void clearBoardMatrix() {
        for (int r = 0; r < grid.length; r++) {
            for (int c = 0; c < cols; c++) {
                if (grid[r][c].occupied) {
                    grid[r][c].occupied = false;
                    grid[r][c].typeId = 0;
                }
            }
        }
    }

    /**
     * Get board statistics
     */
    public BoardStats getBoardStats() {
        int occupiedCells = 0;
        int highestRow = 0;

        for (int r = 0; r < grid.length; r++) {
            for (int c = 0; c < cols; c++) {
                if (grid[r][c].occupied) {
                    occupiedCells++;
                    highestRow = Math.max(highestRow, r);
                }
            }
        }

        return new BoardStats(occupiedCells, highestRow, grid.length, cols);
    }

    // ============================
    // Brick Creation & Movement
    // ============================

    /**
     * Create random brick with type ID consistency
     */
    private BrickRotator createRandomBrickRotator() {
        List<List<int[][]>> allShapes = new ArrayList<>();

        // I - Type 1 (CYAN)
        List<int[][]> i = new ArrayList<>();
        i.add(new int[][]{{1,1,1,1}});
        i.add(new int[][]{{1},{1},{1},{1}});
        i.add(new int[][]{{1,1,1,1}});
        i.add(new int[][]{{1},{1},{1},{1}});
        allShapes.add(i);

        // J - Type 2 (BLUE)
        List<int[][]> j = new ArrayList<>();
        j.add(new int[][]{{2,0,0},{2,2,2}});
        j.add(new int[][]{{2,2},{2,0},{2,0}});
        j.add(new int[][]{{2,2,2},{0,0,2}});
        j.add(new int[][]{{0,2},{0,2},{2,2}});
        allShapes.add(j);

        // L - Type 3 (ORANGE)
        List<int[][]> l = new ArrayList<>();
        l.add(new int[][]{{0,0,3},{3,3,3}});
        l.add(new int[][]{{3,0},{3,0},{3,3}});
        l.add(new int[][]{{3,3,3},{3,0,0}});
        l.add(new int[][]{{3,3},{0,3},{0,3}});
        allShapes.add(l);

        // O - Type 4 (YELLOW)
        List<int[][]> o = new ArrayList<>();
        o.add(new int[][]{{4,4},{4,4}});
        o.add(new int[][]{{4,4},{4,4}});
        o.add(new int[][]{{4,4},{4,4}});
        o.add(new int[][]{{4,4},{4,4}});
        allShapes.add(o);

        // S - Type 5 (GREEN)
        List<int[][]> s = new ArrayList<>();
        s.add(new int[][]{{0,5,5},{5,5,0}});
        s.add(new int[][]{{5,0},{5,5},{0,5}});
        s.add(new int[][]{{0,5,5},{5,5,0}});
        s.add(new int[][]{{5,0},{5,5},{0,5}});
        allShapes.add(s);

        // T - Type 6 (PURPLE)
        List<int[][]> t = new ArrayList<>();
        t.add(new int[][]{{0,6,0},{6,6,6}});
        t.add(new int[][]{{6,0},{6,6},{6,0}});
        t.add(new int[][]{{6,6,6},{0,6,0}});
        t.add(new int[][]{{0,6},{6,6},{0,6}});
        allShapes.add(t);

        // Z - Type 7 (RED)
        List<int[][]> z = new ArrayList<>();
        z.add(new int[][]{{7,7,0},{0,7,7}});
        z.add(new int[][]{{0,7},{7,7},{7,0}});
        z.add(new int[][]{{7,7,0},{0,7,7}});
        z.add(new int[][]{{0,7},{7,7},{7,0}});
        allShapes.add(z);

        int index = random.nextInt(allShapes.size());
        int brickType = index + 1; // Types 1-7

        List<int[][]> shapes = allShapes.get(index);

        return new BrickRotator(shapes, brickType);
    }

    // ============================
    // Collision & Bounds
    // ============================
    private boolean inBounds(int x, int y) {
        return x >= 0 && x < cols && y >= 0 && y < grid.length;
    }

    private boolean isColliding(int x, int y, int[][] shape) {
        if (shape == null) return false;

        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (shape[r][c] == 0) continue;

                int br = y + r;
                int bc = x + c;

                if (!inBounds(bc, br)) return true;
                if (grid[br][bc].occupied) return true;
            }
        }
        return false;
    }

    // ============================
    // Movement Methods
    // ============================

    /**
     * CRITICAL FIX: Enhanced moveBrickDown that locks piece immediately when it can't move
     */
    @Override
    public boolean moveBrickDown() {
        if (!gameActive) return false;

        // Check if piece can move down
        if (!isColliding(currentOffset.x, currentOffset.y + 1, currentBrick.getCurrentShape())) {
            currentOffset.y++;
            return true;
        } else {
            // CRITICAL FIX: Piece cannot move down = lock it immediately
            lockPiece();
            return false;
        }
    }

    @Override
    public boolean moveBrickLeft() {
        if (!gameActive) return false;
        if (!isColliding(currentOffset.x - 1, currentOffset.y, currentBrick.getCurrentShape())) {
            currentOffset.x--;
            return true;
        }
        return false;
    }

    @Override
    public boolean moveBrickRight() {
        if (!gameActive) return false;
        if (!isColliding(currentOffset.x + 1, currentOffset.y, currentBrick.getCurrentShape())) {
            currentOffset.x++;
            return true;
        }
        return false;
    }

    // ============================
    // Enhanced Rotation Logic with Proper Wall Kicks
    // ============================

    /**
     * Complete wall kick offsets for all piece types
     */
    private int[][] getWallKicks(int brickType, int from, int to) {
        // Enhanced kicks for I piece
        if (brickType == 1) { // I piece
            return new int[][]{
                    {0, 0}, {-1, 0}, {2, 0}, {-1, 0}, {2, 0},
                    {0, 1}, {0, 1},  {0, 1}, {0, -1}, {0, -2}
            };
        }

        // Standard SRS for other pieces
        if (brickType >= 2 && brickType <= 7) {
            return new int[][]{
                    {0, 0}, {-1, 0}, {-1, 1}, {0, -2}, {-1, -2},
                    {0, 0}, {1, 0},  {1, 1},  {0, -2}, {1, -2},
                    {0, 0}, {1, 0},  {1, -1}, {0, 2},  {1, 2},
                    {0, 0}, {-1, 0}, {-1, -1},{0, 2},  {-1, 2}
            };
        }

        // Basic wall kicks for fallback
        return new int[][]{
                {0, 0}, {-1, 0}, {1, 0}, {0, -1}, {0, 1}
        };
    }

    @Override
    public boolean rotateLeftBrick() {
        if (!gameActive) return false;

        int original = currentBrick.getCurrentShapeIndex();
        int next = (original + currentBrick.getTotalOrientations() - 1) % currentBrick.getTotalOrientations();
        return attemptRotationWithKicks(original, next);
    }

    /**
     * Rotate brick right (clockwise) - additional method not in interface
     */
    public boolean rotateRightBrick() {
        if (!gameActive) return false;

        int original = currentBrick.getCurrentShapeIndex();
        int next = (original + 1) % currentBrick.getTotalOrientations();
        return attemptRotationWithKicks(original, next);
    }

    /**
     * Unified rotation attempt with wall kicks
     */
    private boolean attemptRotationWithKicks(int from, int to) {
        int[][] rotated = currentBrick.getShape(to);
        int brickType = currentBrick.getBrickType();

        int[][] kicks = getWallKicks(brickType, from, to);

        for (int[] kick : kicks) {
            int nx = currentOffset.x + kick[0];
            int ny = currentOffset.y + kick[1];

            if (!isColliding(nx, ny, rotated)) {
                currentOffset.move(nx, ny);
                currentBrick.setCurrentShape(to);
                return true;
            }
        }
        return false;
    }

    // ============================
    // Spawn Logic
    // ============================

    /**
     * Spawn point definition with proper documentation
     */
    private boolean spawnNextBrick() {
        currentBrick = nextBrick;
        nextBrick = createRandomBrickRotator();

        int[][] shape = currentBrick.getCurrentShape();

        // Spawn X: Center the piece horizontally
        int spawnX = (cols - shape[0].length) / 2;

        // Spawn Y: Top of visible area (row 4) minus piece height for proper visibility
        // This ensures the piece appears fully visible at the top
        int spawnY = HIDDEN_ROWS - shape.length;

        // Ensure spawn Y is not negative
        if (spawnY < 0) spawnY = 0;

        currentOffset = new Point(spawnX, spawnY);

        boolean collision = isColliding(spawnX, spawnY, shape);
        if (collision) {
            gameActive = false;
        }
        return !collision;
    }

    // ============================
    // Ghost / View
    // ============================
    private int calculateGhostY() {
        int gy = currentOffset.y;
        while (!isColliding(currentOffset.x, gy + 1, currentBrick.getCurrentShape())) {
            gy++;
        }
        return gy;
    }

    // ============================
    // CRITICAL FIX: Enhanced Locking with Comprehensive Debugging
    // ============================

    /**
     * Lock the current piece onto the board
     * FIXED: Enhanced debugging and coordinate verification
     */
    private void lockPiece() {
        int[][] shape = currentBrick.getCurrentShape();
        int brickType = currentBrick.getBrickType();

        System.out.println("=== LOCK PIECE DEBUG START ===");
        System.out.println("Locking brick type: " + brickType);
        System.out.println("Brick position (logical): (" + currentOffset.x + ", " + currentOffset.y + ")");
        System.out.println("Brick shape dimensions: " + shape.length + "x" + (shape.length > 0 ? shape[0].length : 0));

        int lockedCells = 0;
        int visibleLockedCells = 0;

        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (shape[r][c] != 0) {
                    int logicalRow = currentOffset.y + r;
                    int logicalCol = currentOffset.x + c;
                    int visualRow = logicalRow - HIDDEN_ROWS;

                    if (inBounds(logicalCol, logicalRow)) {
                        grid[logicalRow][logicalCol].occupied = true;
                        grid[logicalRow][logicalCol].typeId = brickType;
                        lockedCells++;

                        // Check if this cell is in visible area
                        if (visualRow >= 0 && visualRow < DEFAULT_ROWS) {
                            visibleLockedCells++;
                            System.out.println("Visible locked: logical(" + logicalCol + "," + logicalRow +
                                    ") -> visual(" + logicalCol + "," + visualRow + ") type: " + brickType);
                        } else {
                            System.out.println("Hidden locked: logical(" + logicalCol + "," + logicalRow +
                                    ") -> visual(" + logicalCol + "," + visualRow + ") type: " + brickType);
                        }
                    }
                }
            }
        }

        System.out.println("Total cells locked: " + lockedCells);
        System.out.println("Visible cells locked: " + visibleLockedCells);

        // Verify the visible matrix immediately after locking
        verifyVisibleMatrixAfterLock();

        System.out.println("=== LOCK PIECE DEBUG END ===");

        // CRITICAL: Spawn the next brick immediately after locking
        spawnNextBrick();
    }

    /**
     * Verify visible matrix after locking to ensure pieces are properly stored
     */
    private void verifyVisibleMatrixAfterLock() {
        int[][] visibleMatrix = getVisibleBoardMatrix();
        int visibleFilledCells = 0;

        System.out.println("=== VISIBLE MATRIX VERIFICATION ===");
        System.out.println("Visible matrix size: " + visibleMatrix.length + "x" +
                (visibleMatrix.length > 0 ? visibleMatrix[0].length : 0));

        for (int visualRow = 0; visualRow < visibleMatrix.length; visualRow++) {
            int filledInRow = 0;
            for (int col = 0; col < visibleMatrix[visualRow].length; col++) {
                if (visibleMatrix[visualRow][col] != 0) {
                    visibleFilledCells++;
                    filledInRow++;
                }
            }
            if (filledInRow > 0) {
                System.out.println("Row " + visualRow + " has " + filledInRow + " filled cells");
            }
        }

        System.out.println("Total filled cells in visible matrix: " + visibleFilledCells);

        // Print first few rows for detailed inspection
        System.out.println("First 5 rows of visible matrix:");
        for (int visualRow = 0; visualRow < Math.min(5, visibleMatrix.length); visualRow++) {
            StringBuilder rowStr = new StringBuilder();
            for (int col = 0; col < visibleMatrix[visualRow].length; col++) {
                rowStr.append(visibleMatrix[visualRow][col]).append(" ");
            }
            System.out.println("Row " + visualRow + ": " + rowStr.toString());
        }
        System.out.println("=== END VERIFICATION ===");
    }

    // ============================
    // Row Clearing
    // ============================

    private boolean isRowFull(int row) {
        for (int c = 0; c < cols; c++) {
            if (!grid[row][c].occupied) return false;
        }
        return true;
    }

    /**
     * Remove row by copying CELL VALUES, not cell references
     */
    private void removeRow(int row) {
        for (int r = row; r > 0; r--) {
            for (int c = 0; c < cols; c++) {
                grid[r][c].occupied = grid[r-1][c].occupied;
                grid[r][c].typeId = grid[r-1][c].typeId;
            }
        }

        for (int c = 0; c < cols; c++) {
            grid[0][c].occupied = false;
            grid[0][c].typeId = 0;
        }
    }

    // ============================
    // Helper Methods
    // ============================

    /**
     * Get total board height including hidden rows
     */
    public int getTotalHeight() {
        return grid.length;
    }

    /**
     * Get number of hidden rows
     */
    public static int getHiddenRows() {
        return HIDDEN_ROWS;
    }

    /**
     * Check if the current brick can move in the specified direction
     */
    public boolean canMove(int dx, int dy) {
        return !isColliding(currentOffset.x + dx, currentOffset.y + dy, currentBrick.getCurrentShape());
    }

    public BrickRotator getCurrentBrick() { return currentBrick; }
    public Point getCurrentBrickOffset() { return new Point(currentOffset); }

    /**
     * Check if game is over (spawn collision)
     */
    public boolean isGameOver() {
        return !gameActive;
    }

    // ============================
    // Board Statistics Inner Class
    // ============================

    /**
     * Inner class to represent board statistics
     */
    public static class BoardStats {
        private final int occupiedCells;
        private final int highestRow;
        private final int totalRows;
        private final int totalCols;

        public BoardStats(int occupiedCells, int highestRow, int totalRows, int totalCols) {
            this.occupiedCells = occupiedCells;
            this.highestRow = highestRow;
            this.totalRows = totalRows;
            this.totalCols = totalCols;
        }

        public int getOccupiedCells() { return occupiedCells; }
        public int getHighestRow() { return highestRow; }
        public int getTotalRows() { return totalRows; }
        public int getTotalCols() { return totalCols; }
        public double getOccupancyPercentage() {
            return (double) occupiedCells / (totalRows * totalCols) * 100.0;
        }

        @Override
        public String toString() {
            return String.format("BoardStats{occupied=%d/%d (%.1f%%), highestRow=%d}",
                    occupiedCells, totalRows * totalCols, getOccupancyPercentage(), highestRow);
        }
    }

    /**
     * Get detailed board information
     */
    public String getBoardInfo() {
        BoardStats stats = getBoardStats();
        return String.format(
                "Board: %dx%d (visible: %dx%d + %d hidden rows), %s",
                cols, grid.length, cols, rows, HIDDEN_ROWS, stats.toString()
        );
    }

    /**
     * Test method to verify coordinate system is working
     */
    public void testCoordinateSystem() {
        System.out.println("=== COORDINATE SYSTEM TEST ===");
        System.out.println("Hidden rows: " + HIDDEN_ROWS);
        System.out.println("Total grid rows: " + grid.length);
        System.out.println("Visible rows: " + DEFAULT_ROWS);

        // Test: Fill bottom row and check if it appears in visible matrix
        for (int c = 0; c < cols; c++) {
            grid[grid.length - 1][c].occupied = true;
            grid[grid.length - 1][c].typeId = 1; // Cyan
        }

        int[][] visible = getVisibleBoardMatrix();
        int bottomRowFilled = 0;
        int bottomVisualRow = visible.length - 1;

        for (int c = 0; c < visible[bottomVisualRow].length; c++) {
            if (visible[bottomVisualRow][c] != 0) {
                bottomRowFilled++;
            }
        }

        System.out.println("Bottom visible row (" + bottomVisualRow + ") filled cells: " + bottomRowFilled);
        System.out.println("Expected: " + cols + ", Got: " + bottomRowFilled);

        // Clear test data
        for (int c = 0; c < cols; c++) {
            grid[grid.length - 1][c].occupied = false;
            grid[grid.length - 1][c].typeId = 0;
        }
        System.out.println("=== END COORDINATE TEST ===");
    }
}