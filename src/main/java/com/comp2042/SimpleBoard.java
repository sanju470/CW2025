package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javafx.scene.paint.Color;
import com.comp2042.logic.bricks.BrickRotator;

/**
 * SimpleBoard: Represents the Tetris board and manages pieces, collisions, and row clearing.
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
     * Merge brick to background
     */
    @Override
    public void mergeBrickToBackground() {
        lockPiece();
    }

    /**
     * Create new brick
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
        mergeBrickToBackground();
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

        return new ClearRow(cleared, getBoardMatrix(), score.getScore(), clearedRows);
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
    }

    /**
     * Get view data for current brick
     */
    @Override
    public ViewData getViewData() {
        return new ViewData(
                currentBrick.getCurrentShape(),
                currentOffset.x,
                currentOffset.y,
                calculateGhostY(),
                currentBrick.getBrickType(),
                false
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
    // Additional Board Operations
    // ============================

    /**
     * Get the visible board matrix (excluding hidden rows)
     */
    public int[][] getVisibleBoardMatrix() {
        int visibleRows = grid.length - HIDDEN_ROWS;
        int[][] result = new int[visibleRows][cols];

        for (int r = 0; r < visibleRows; r++) {
            for (int c = 0; c < cols; c++) {
                int logicalRow = r + HIDDEN_ROWS;
                result[r][c] = grid[logicalRow][c].occupied ? grid[logicalRow][c].typeId : 0;
            }
        }

        return result;
    }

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
     * Create random brick with type ID consistency - FIXED VERSION
     */
    private BrickRotator createRandomBrickRotator() {
        List<List<int[][]>> allShapes = new ArrayList<>();

        // I - Type 1 (CYAN)
        List<int[][]> i = new ArrayList<>();
        i.add(new int[][]{{0,0,0,0},{1,1,1,1},{0,0,0,0},{0,0,0,0}});
        i.add(new int[][]{{0,0,1,0},{0,0,1,0},{0,0,1,0},{0,0,1,0}});
        i.add(new int[][]{{0,0,0,0},{0,0,0,0},{1,1,1,1},{0,0,0,0}});
        i.add(new int[][]{{0,1,0,0},{0,1,0,0},{0,1,0,0},{0,1,0,0}});
        allShapes.add(i);

        // J - Type 2 (BLUE)
        List<int[][]> j = new ArrayList<>();
        j.add(new int[][]{{2,0,0},{2,2,2},{0,0,0}});
        j.add(new int[][]{{0,2,2},{0,2,0},{0,2,0}});
        j.add(new int[][]{{0,0,0},{2,2,2},{0,0,2}});
        j.add(new int[][]{{0,2,0},{0,2,0},{2,2,0}});
        allShapes.add(j);

        // L - Type 3 (ORANGE)
        List<int[][]> l = new ArrayList<>();
        l.add(new int[][]{{0,0,3},{3,3,3},{0,0,0}});
        l.add(new int[][]{{0,3,0},{0,3,0},{0,3,3}});
        l.add(new int[][]{{0,0,0},{3,3,3},{3,0,0}});
        l.add(new int[][]{{3,3,0},{0,3,0},{0,3,0}});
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
        s.add(new int[][]{{0,5,5},{5,5,0},{0,0,0}});
        s.add(new int[][]{{0,5,0},{0,5,5},{0,0,5}});
        s.add(new int[][]{{0,0,0},{0,5,5},{5,5,0}});
        s.add(new int[][]{{5,0,0},{5,5,0},{0,5,0}});
        allShapes.add(s);

        // T - Type 6 (PURPLE)
        List<int[][]> t = new ArrayList<>();
        t.add(new int[][]{{0,6,0},{6,6,6},{0,0,0}});
        t.add(new int[][]{{0,6,0},{0,6,6},{0,6,0}});
        t.add(new int[][]{{0,0,0},{6,6,6},{0,6,0}});
        t.add(new int[][]{{0,6,0},{6,6,0},{0,6,0}});
        allShapes.add(t);

        // Z - Type 7 (RED)
        List<int[][]> z = new ArrayList<>();
        z.add(new int[][]{{7,7,0},{0,7,7},{0,0,0}});
        z.add(new int[][]{{0,0,7},{0,7,7},{0,7,0}});
        z.add(new int[][]{{0,0,0},{7,7,0},{0,7,7}});
        z.add(new int[][]{{0,7,0},{7,7,0},{7,0,0}});
        allShapes.add(z);

        int index = random.nextInt(allShapes.size());
        int brickType = index + 1; // Types 1-7

        List<int[][]> shapes = allShapes.get(index);

        // FIX: Use the existing 2-parameter constructor but ensure type consistency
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

    public boolean moveBrickDown() {
        if (!isColliding(currentOffset.x, currentOffset.y + 1, currentBrick.getCurrentShape())) {
            currentOffset.y++;
            return true;
        }
        return false;
    }

    public boolean moveBrickLeft() {
        if (!isColliding(currentOffset.x - 1, currentOffset.y, currentBrick.getCurrentShape())) {
            currentOffset.x--;
            return true;
        }
        return false;
    }

    public boolean moveBrickRight() {
        if (!isColliding(currentOffset.x + 1, currentOffset.y, currentBrick.getCurrentShape())) {
            currentOffset.x++;
            return true;
        }
        return false;
    }

    // Wall kick offsets for rotation
    private int[][] getWallKicks(int t, int from, int to) {
        return new int[][]{{0,0},{-1,0},{1,0},{0,-1},{0,1}};
    }

    public boolean rotateLeftBrick() {
        int original = currentBrick.getCurrentShapeIndex();
        int next = (original + currentBrick.getTotalOrientations() - 1) % currentBrick.getTotalOrientations();
        int[][] rotated = currentBrick.getShape(next);

        for (int[] k : getWallKicks(currentBrick.getBrickType(), original, next)) {
            int nx = currentOffset.x + k[0];
            int ny = currentOffset.y + k[1];
            if (!isColliding(nx, ny, rotated)) {
                currentOffset.move(nx, ny);
                currentBrick.setCurrentShape(next);
                return true;
            }
        }
        return false;
    }

    public boolean rotateRightBrick() {
        int original = currentBrick.getCurrentShapeIndex();
        int next = (original + 1) % currentBrick.getTotalOrientations();
        int[][] rotated = currentBrick.getShape(next);

        for (int[] k : getWallKicks(currentBrick.getBrickType(), original, next)) {
            int nx = currentOffset.x + k[0];
            int ny = currentOffset.y + k[1];
            if (!isColliding(nx, ny, rotated)) {
                currentOffset.move(nx, ny);
                currentBrick.setCurrentShape(next);
                return true;
            }
        }
        return false;
    }

    // ============================
    // Spawning
    // ============================
    private boolean spawnNextBrick() {
        currentBrick = nextBrick;
        nextBrick = createRandomBrickRotator();

        int[][] shape = currentBrick.getCurrentShape();
        int spawnX = (cols - shape[0].length) / 2;
        int spawnY = 0;

        currentOffset = new Point(spawnX, spawnY);

        boolean collision = isColliding(spawnX, spawnY, shape);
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
    // Locking
    // ============================

    /**
     * Lock the current piece onto the board - FIXED VERSION
     */
    private void lockPiece() {
        int[][] shape = currentBrick.getCurrentShape();
        int brickType = currentBrick.getBrickType();

        System.out.println("Locking brick type: " + brickType); // DEBUG

        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (shape[r][c] == 0) continue;

                int br = currentOffset.y + r;
                int bc = currentOffset.x + c;

                if (!inBounds(bc, br)) continue;

                // FIX: Always use the brick type, not the shape value
                // The BrickRotator overwrites shape values with brickType anyway
                int cellTypeId = brickType;

                // Validate type ID
                if (cellTypeId < 1 || cellTypeId > 7) {
                    System.err.println("Invalid brick type: " + cellTypeId + ", forcing to type: " + brickType);
                    cellTypeId = brickType;
                }

                grid[br][bc].occupied = true;
                grid[br][bc].typeId = cellTypeId;

                System.out.println("Set cell [" + br + "][" + bc + "] to type: " + cellTypeId); // DEBUG
            }
        }

        // Debug: print board state after locking
        printBoardState();
    }

    /**
     * Debug method to print board state
     */
    private void printBoardState() {
        System.out.println("=== BOARD STATE AFTER LOCKING ===");
        int landedCount = 0;
        for (int r = 0; r < grid.length; r++) {
            for (int c = 0; c < cols; c++) {
                if (grid[r][c].occupied) {
                    landedCount++;
                    System.out.println("Cell [" + r + "][" + c + "] = " + grid[r][c].typeId);
                }
            }
        }
        System.out.println("Total landed cells: " + landedCount);
        System.out.println("=================================");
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

    private void removeRow(int row) {
        for (int r = row; r > 0; r--) {
            for (int c = 0; c < cols; c++) {
                grid[r][c] = grid[r-1][c];
            }
        }

        for (int c = 0; c < cols; c++) {
            grid[0][c] = new Cell();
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
        int[][] shape = currentBrick.getCurrentShape();
        int spawnX = (cols - shape[0].length) / 2;
        int spawnY = 0;
        return isColliding(spawnX, spawnY, shape);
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
}