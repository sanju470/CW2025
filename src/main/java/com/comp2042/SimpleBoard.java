package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javafx.scene.paint.Color;
import com.comp2042.logic.bricks.BrickRotator;

/**
 * SimpleBoard: Represents the Tetris board and manages pieces, collisions, and row clearing.
 * FIXED: Proper board state management and brick locking
 * Now includes board matrix operations and management
 */
public class SimpleBoard implements Board {

    public static final int DEFAULT_ROWS = 20;
    public static final int DEFAULT_COLS = 10;
    private static final int HIDDEN_ROWS = 4; // Rows hidden above the visible board

    private final int rows;
    private final int cols;

    /** Each cell stores occupancy, color, and typeId for landed pieces */
    public static class Cell {
        public boolean occupied = false;
        public Color color = Color.BLACK;
        public int typeId = 0;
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

        System.out.println("DEBUG: Board initialized with " + grid.length + " rows (" + rows + " visible + " + HIDDEN_ROWS + " hidden)");
    }

    // ============================
    // Board Matrix Operations and Management
    // ============================

    /**
     * Get the current board matrix for rendering
     * Returns a 2D array where 0 = empty, 1-7 = brick types
     */
    @Override
    public int[][] getBoardMatrix() {
        int[][] result = new int[grid.length][cols];
        int occupiedCells = 0;

        for (int r = 0; r < grid.length; r++) {
            for (int c = 0; c < cols; c++) {
                result[r][c] = grid[r][c].occupied ? grid[r][c].typeId : 0;
                if (grid[r][c].occupied) {
                    occupiedCells++;
                }
            }
        }

        System.out.println("DEBUG: getBoardMatrix() - " + occupiedCells + " occupied cells");
        return result;
    }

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
            System.out.println("DEBUG: Invalid board matrix update");
            return;
        }

        int updatedCells = 0;
        for (int r = 0; r < grid.length; r++) {
            for (int c = 0; c < cols; c++) {
                boolean newOccupied = newMatrix[r][c] != 0;
                if (grid[r][c].occupied != newOccupied) {
                    grid[r][c].occupied = newOccupied;
                    grid[r][c].typeId = newMatrix[r][c];
                    grid[r][c].color = getColorForType(newMatrix[r][c]);
                    updatedCells++;
                }
            }
        }

        System.out.println("DEBUG: Updated " + updatedCells + " cells from external matrix");
    }

    /**
     * Clear the entire board matrix
     */
    public void clearBoardMatrix() {
        int clearedCells = 0;
        for (int r = 0; r < grid.length; r++) {
            for (int c = 0; c < cols; c++) {
                if (grid[r][c].occupied) {
                    grid[r][c].occupied = false;
                    grid[r][c].typeId = 0;
                    grid[r][c].color = Color.BLACK;
                    clearedCells++;
                }
            }
        }
        System.out.println("DEBUG: Cleared " + clearedCells + " cells from board");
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

    /**
     * Check if a specific cell is empty
     */
    @Override
    public boolean isCellEmpty(int row, int col) {
        int realRow = row + HIDDEN_ROWS;
        return !grid[realRow][col].occupied;
    }

    /**
     * Get board dimensions
     */
    @Override
    public int getWidth() { return cols; }

    @Override
    public int getHeight() { return rows; }

    // ============================
    // Brick Creation
    // ============================
    private BrickRotator createRandomBrickRotator() {
        List<List<int[][]>> allShapes = new ArrayList<>();

        // O - Type 1
        List<int[][]> o = new ArrayList<>();
        o.add(new int[][]{{1,1},{1,1}});
        allShapes.add(o);

        // I - Type 2
        List<int[][]> i = new ArrayList<>();
        i.add(new int[][]{{0,0,0,0},{2,2,2,2},{0,0,0,0},{0,0,0,0}});
        i.add(new int[][]{{0,2},{0,2},{0,2},{0,2}});
        allShapes.add(i);

        // T - Type 3
        List<int[][]> t = new ArrayList<>();
        t.add(new int[][]{{0,3,0},{3,3,3}});
        t.add(new int[][]{{3,0},{3,3},{3,0}});
        t.add(new int[][]{{3,3,3},{0,3,0}});
        t.add(new int[][]{{0,3},{3,3},{0,3}});
        allShapes.add(t);

        // S - Type 4
        List<int[][]> s = new ArrayList<>();
        s.add(new int[][]{{0,4,4},{4,4,0}});
        s.add(new int[][]{{4,0},{4,4},{0,4}});
        allShapes.add(s);

        // Z - Type 5
        List<int[][]> z = new ArrayList<>();
        z.add(new int[][]{{5,5,0},{0,5,5}});
        z.add(new int[][]{{0,5},{5,5},{5,0}});
        allShapes.add(z);

        // J - Type 6
        List<int[][]> j = new ArrayList<>();
        j.add(new int[][]{{6,0,0},{6,6,6}});
        j.add(new int[][]{{6,6},{6,0},{6,0}});
        j.add(new int[][]{{6,6,6},{0,0,6}});
        j.add(new int[][]{{0,6},{0,6},{6,6}});
        allShapes.add(j);

        // L - Type 7
        List<int[][]> l = new ArrayList<>();
        l.add(new int[][]{{0,0,7},{7,7,7}});
        l.add(new int[][]{{7,0},{7,0},{7,7}});
        l.add(new int[][]{{7,7,7},{7,0,0}});
        l.add(new int[][]{{7,7},{0,7},{0,7}});
        allShapes.add(l);

        int index = random.nextInt(allShapes.size());
        int brickType = index + 1;
        System.out.println("DEBUG: Created brick type: " + brickType);
        return new BrickRotator(allShapes.get(index), brickType);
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
    // Movement
    // ============================
    @Override
    public boolean canMove(BrickRotator brick, int dx, int dy) {
        return !isColliding(currentOffset.x + dx, currentOffset.y + dy, brick.getCurrentShape());
    }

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
        int spawnX = (cols - shape[0].length) / 2; // center horizontally
        int spawnY = 0; // top of hidden rows

        currentOffset = new Point(spawnX, spawnY);

        boolean collision = isColliding(spawnX, spawnY, shape);
        if (collision) {
            System.out.println("DEBUG: Game Over - collision at spawn");
        }
        return !collision;
    }

    @Override
    public boolean createNewBrick() {
        return spawnNextBrick();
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
    // Locking and Colors - CRITICAL FIX
    // ============================
    private Color getColorForType(int type) {
        return switch (type) {
            case 1 -> Color.YELLOW;
            case 2 -> Color.CYAN;
            case 3 -> Color.PURPLE;
            case 4 -> Color.LIME;
            case 5 -> Color.RED;
            case 6 -> Color.BLUE;
            case 7 -> Color.ORANGE;
            default -> Color.BLACK;
        };
    }

    private void lockPiece() {
        int[][] shape = currentBrick.getCurrentShape();
        int lockedCells = 0;

        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (shape[r][c] == 0) continue;
                int br = currentOffset.y + r;
                int bc = currentOffset.x + c;
                if (!inBounds(bc, br)) continue;

                // CRITICAL: Set both occupied flag AND typeId
                grid[br][bc].occupied = true;
                grid[br][bc].typeId = shape[r][c];
                grid[br][bc].color = getColorForType(shape[r][c]);
                lockedCells++;

                System.out.println("DEBUG: Locked brick cell at (" + br + "," + bc + ") with type: " + shape[r][c]);
            }
        }

        System.out.println("DEBUG: Locked " + lockedCells + " cells from brick type: " + currentBrick.getBrickType());
    }

    @Override
    public void mergeBrickToBackground() {
        System.out.println("DEBUG: Merging brick to background...");
        lockPiece();

        // Debug: Print first few rows of board state
        debugPrintBoardState();
    }

    // ============================
    // Row Clearing
    // ============================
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
            System.out.println("DEBUG: Cleared " + cleared + " rows");
        }

        return new ClearRow(cleared, getBoardMatrix(), score.getScore(), clearedRows);
    }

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
    // Game Management
    // ============================
    @Override
    public Score getScore() { return score; }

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

        System.out.println("DEBUG: New game started");
    }

    @Override
    public void addBrickToBoard(BrickRotator brick) {
        mergeBrickToBackground();
    }

    public BrickRotator getCurrentBrick() { return currentBrick; }
    public Point getCurrentBrickOffset() { return new Point(currentOffset); }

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
    }

    // Debug method
    private void debugPrintBoardState() {
        System.out.println("=== CURRENT BOARD STATE ===");
        int[][] matrix = getBoardMatrix();
        for (int r = 0; r < Math.min(8, matrix.length); r++) { // Show first 8 rows
            StringBuilder row = new StringBuilder();
            for (int c = 0; c < matrix[r].length; c++) {
                row.append(matrix[r][c] == 0 ? "." : matrix[r][c]);
            }
            System.out.println("Row " + r + ": " + row.toString());
        }
        System.out.println("===========================");
    }
}