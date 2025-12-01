package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import com.comp2042.logic.bricks.BrickRotator;

/**
 * SimpleBoard: Represents the Tetris board and manages pieces, collisions, and row clearing.
 * ADDED: Garbage line functionality for boss mode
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
     * Returns a 2D array where 0 = empty, 1-7 = brick types, 8 = garbage block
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
     * FIXED: Check for full lines and clear them
     * Returns information about cleared rows
     */
    @Override
    public ClearRow clearRows() {
        List<Integer> fullRows = checkFullLines();

        if (fullRows.isEmpty()) {
            return new ClearRow(0, getVisibleBoardMatrix(), score.getScore(), new ArrayList<>());
        }

        System.out.println("clearRows() called - Found full rows: " + fullRows);

        // Store BEFORE state for animation
        int[][] beforeMatrix = getVisibleBoardMatrix();
        List<Integer> visualRows = new ArrayList<>();

        for (Integer logicalRow : fullRows) {
            int visualRow = logicalRow - HIDDEN_ROWS;
            if (visualRow >= 0 && visualRow < DEFAULT_ROWS) {
                visualRows.add(visualRow);
            }
        }

        // Sort rows from bottom to top for proper removal
        fullRows.sort(Collections.reverseOrder());

        // Actually delete the rows
        for (int logicalRowIndex : fullRows) {
            deleteLine(logicalRowIndex);
        }

        // Update score
        int linesCleared = fullRows.size();
        score.addLines(linesCleared);

        System.out.println("Rows cleared: " + linesCleared + ", Score: " + score.getScore());

        // Return AFTER state for GUI update
        return new ClearRow(linesCleared, getVisibleBoardMatrix(), score.getScore(), visualRows);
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
    // NEW: Boss Mode Garbage Line Method
    // ============================

    /**
     * Add a garbage line from the bottom (boss attack)
     * Creates a line with one random hole
     */
    public void addGarbageLine() {
        System.out.println("=== ADDING GARBAGE LINE ===");

        // Check if board is already full (game over condition)
        for (int col = 0; col < cols; col++) {
            if (grid[HIDDEN_ROWS][col].occupied) {
                System.out.println("Board is full! Garbage line would cause game over");
                return;
            }
        }

        // Shift all rows UP by one (bottom row gets discarded)
        for (int r = 0; r < grid.length - 1; r++) {
            for (int c = 0; c < cols; c++) {
                grid[r][c].occupied = grid[r + 1][c].occupied;
                grid[r][c].typeId = grid[r + 1][c].typeId;
            }
        }

        // Create new garbage line at the bottom with one hole
        int hole = random.nextInt(cols);
        for (int c = 0; c < cols; c++) {
            if (c == hole) {
                // Empty hole
                grid[grid.length - 1][c].occupied = false;
                grid[grid.length - 1][c].typeId = 0;
            } else {
                // Garbage block (type 8 = grey)
                grid[grid.length - 1][c].occupied = true;
                grid[grid.length - 1][c].typeId = 8;
            }
        }

        System.out.println("Garbage line added with hole at column: " + hole);

        // Check if current brick position needs adjustment
        adjustBrickForRisingBoard();
    }

    /**
     * Adjust current brick position when board rises
     */
    private void adjustBrickForRisingBoard() {
        if (currentBrick == null) return;

        // Move brick up by one row to compensate for rising board
        if (currentOffset.y > HIDDEN_ROWS) {
            currentOffset.y--;
            System.out.println("Adjusted brick position up to: " + currentOffset.y);
        }

        // If brick is now colliding with board (shouldn't happen with proper adjustment), move it up further
        if (isColliding(currentOffset.x, currentOffset.y, currentBrick.getCurrentShape())) {
            int attempts = 0;
            while (isColliding(currentOffset.x, currentOffset.y, currentBrick.getCurrentShape()) && attempts < 5) {
                currentOffset.y--;
                attempts++;
            }
            if (attempts >= 5) {
                System.out.println("Warning: Brick adjustment failed after garbage line");
            }
        }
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
     * FIXED: Removed spawnNextBrick() call to fix row clearing timing
     */
    private void lockPiece() {
        int[][] shape = currentBrick.getCurrentShape();
        int brickType = currentBrick.getBrickType();

        System.out.println("Locking piece type " + brickType + " at position (" +
                currentOffset.x + ", " + currentOffset.y + ")");

        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (shape[r][c] != 0) {
                    int logicalRow = currentOffset.y + r;
                    int logicalCol = currentOffset.x + c;

                    if (inBounds(logicalCol, logicalRow)) {
                        // Debug logging
                        if (logicalRow >= HIDDEN_ROWS) {
                            int visualRow = logicalRow - HIDDEN_ROWS;
                            System.out.println("  Cell at (visual row=" + visualRow + ", col=" + logicalCol + ") locked");
                        }

                        grid[logicalRow][logicalCol].occupied = true;
                        grid[logicalRow][logicalCol].typeId = brickType;
                    }
                }
            }
        }

        System.out.println("Piece locked successfully. Current board state preserved for row clearing.");
        // REMOVED: spawnNextBrick(); // This was causing the timing issue!
    }

    // ============================
    // Row Clearing Methods - FIXED ARRAY INDEX ISSUE
    // ============================

    /**
     * Check for full rows in the entire board (including hidden rows)
     * Returns list of logical row indices that are full (0-23)
     */
    public List<Integer> checkFullLines() {
        List<Integer> fullLines = new ArrayList<>();
        for (int row = 0; row < grid.length; row++) {
            boolean full = true;
            for (int col = 0; col < cols; col++) {
                if (!grid[row][col].occupied) {
                    full = false;
                    break;
                }
            }
            if (full) {
                fullLines.add(row);
            }
        }
        return fullLines;
    }

    /**
     * CRITICAL FIX: Delete a specific row and shift all rows above it down
     * Fixed array index out of bounds issue
     * @param rowIndex Logical row index to delete (0-23 for 20+4 hidden rows)
     */
    public void deleteLine(int rowIndex) {
        // Validate row index
        if (rowIndex < 0 || rowIndex >= grid.length) {
            System.err.println("❌ deleteLine: Invalid row index " + rowIndex +
                    ". Grid length: " + grid.length);
            return;
        }

        System.out.println("Deleting line at logical row: " + rowIndex + " (visual row: " + (rowIndex - HIDDEN_ROWS) + ")");

        // Shift all rows above the deleted row down
        // Start from the row to delete and go UP to row 1 (skip row 0)
        for (int row = rowIndex; row > 0; row--) {
            for (int col = 0; col < cols; col++) {
                grid[row][col].occupied = grid[row - 1][col].occupied;
                grid[row][col].typeId = grid[row - 1][col].typeId;
            }
        }

        // Clear the top row (row 0)
        for (int col = 0; col < cols; col++) {
            grid[0][col].occupied = false;
            grid[0][col].typeId = 0;
        }

        System.out.println("✓ Line deletion completed for logical row: " + rowIndex);
    }

    /**
     * Check if a specific row is completely filled
     */
    private boolean isRowFull(int row) {
        for (int c = 0; c < cols; c++) {
            if (!grid[row][c].occupied) return false;
        }
        return true;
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

    /**
     * Test row clearing functionality
     */
    public void testRowClearing() {
        System.out.println("=== ROW CLEARING TEST ===");

        // Fill a row completely
        int testRow = grid.length - 5; // Choose a row near bottom
        for (int c = 0; c < cols; c++) {
            grid[testRow][c].occupied = true;
            grid[testRow][c].typeId = 1;
        }

        System.out.println("Filled row " + testRow + " completely");

        // Check if row is full
        System.out.println("Row " + testRow + " is full: " + isRowFull(testRow));

        // Get full rows
        List<Integer> fullRows = checkFullLines();
        System.out.println("Full rows found: " + fullRows);

        // Clear rows
        ClearRow result = clearRows();
        System.out.println("Cleared " + result.getLinesRemoved() + " rows");

        // Verify the row was cleared
        System.out.println("Row " + testRow + " is now full: " + isRowFull(testRow));
        System.out.println("=== END ROW CLEARING TEST ===");
    }

    /**
     * Test garbage line functionality
     */
    public void testGarbageLine() {
        System.out.println("=== GARBAGE LINE TEST ===");

        // Save initial state
        int initialOccupied = getBoardStats().getOccupiedCells();

        // Add a garbage line
        addGarbageLine();

        // Check new state
        int afterOccupied = getBoardStats().getOccupiedCells();
        int garbageBlocksAdded = (cols - 1); // All columns except the hole

        System.out.println("Initial occupied cells: " + initialOccupied);
        System.out.println("After garbage line occupied cells: " + afterOccupied);
        System.out.println("Expected increase: " + garbageBlocksAdded);
        System.out.println("Actual increase: " + (afterOccupied - initialOccupied));

        // Check that garbage blocks have type 8
        int garbageBlocksCount = 0;
        for (int r = 0; r < grid.length; r++) {
            for (int c = 0; c < cols; c++) {
                if (grid[r][c].typeId == 8) {
                    garbageBlocksCount++;
                }
            }
        }
        System.out.println("Garbage blocks (type 8) found: " + garbageBlocksCount);

        System.out.println("=== END GARBAGE LINE TEST ===");
    }
}