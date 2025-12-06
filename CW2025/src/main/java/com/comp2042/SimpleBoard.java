package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import com.comp2042.logic.bricks.BrickRotator;

/**
 * Implementation of the Board interface representing the Tetris game board.
 * Manages the game grid, brick movement, collision detection, scoring, and game state.
 * Includes hidden rows at the top for brick spawning and rotation.
 */
public class SimpleBoard implements Board {

    /** Default visible rows (standard Tetris) */
    public static final int DEFAULT_ROWS = 20;
    /** Default visible columns (standard Tetris) */
    public static final int DEFAULT_COLS = 10;
    /** Hidden rows at the top for brick spawning and rotation */
    public static final int HIDDEN_ROWS = 4;

    private final int rows;
    private final int cols;

    /**
     * Represents a single cell on the game board.
     * Contains occupancy status and brick type information.
     */
    public static class Cell {
        /** Whether this cell is occupied by a brick */
        public boolean occupied = false;

        /** Type identifier of the brick occupying this cell (0-7) */
        public int typeId = 0;

        /** Default constructor for an empty cell */
        public Cell() {}

        /**
         * Creates a cell with specified properties.
         *
         * @param occupied Whether the cell is occupied
         * @param typeId Type identifier of the brick
         */
        public Cell(boolean occupied, int typeId) {
            this.occupied = occupied;
            this.typeId = typeId;
        }

        /**
         * Creates a deep copy of this cell.
         *
         * @return New Cell instance with same properties
         */
        public Cell copy() {
            return new Cell(this.occupied, this.typeId);
        }

        @Override
        public String toString() {
            return occupied ? String.valueOf(typeId) : ".";
        }
    }

    // Core game state
    private Cell[][] grid;
    private BrickRotator currentBrick;
    private BrickRotator nextBrick;
    private Point currentOffset;
    private final Score score;
    private final Random random;
    private boolean gameActive = true;

    /**
     * Constructs a SimpleBoard with default dimensions (20x10 visible).
     */
    public SimpleBoard() {
        this(DEFAULT_ROWS, DEFAULT_COLS);
    }

    /**
     * Constructs a SimpleBoard with specified visible dimensions.
     *
     * @param rows Number of visible rows
     * @param cols Number of visible columns
     */
    public SimpleBoard(int rows, int cols) {
        this.rows = rows;
        this.cols = cols;

        // Initialize grid with hidden rows for spawning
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

    // ==================== Board Interface Implementation ====================

    /**
     * Gets the complete board matrix including hidden rows.
     *
     * @return 2D array where 0=empty, 1-7=brick types, 8=garbage blocks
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
     * Gets only the visible board matrix (excluding hidden rows).
     *
     * @return 2D array of visible board (20x10 by default)
     */
    public int[][] getVisibleBoardMatrix() {
        int visibleRows = DEFAULT_ROWS;
        int[][] result = new int[visibleRows][cols];

        for (int visibleRow = 0; visibleRow < visibleRows; visibleRow++) {
            for (int col = 0; col < cols; col++) {
                int logicalRow = visibleRow + HIDDEN_ROWS;
                if (logicalRow < grid.length) {
                    result[visibleRow][col] = grid[logicalRow][col].occupied ? grid[logicalRow][col].typeId : 0;
                } else {
                    result[visibleRow][col] = 0;
                }
            }
        }

        return result;
    }

    /**
     * Gets the width (columns) of the visible board.
     *
     * @return Number of columns
     */
    @Override
    public int getWidth() {
        return cols;
    }

    /**
     * Gets the height (rows) of the visible board.
     *
     * @return Number of visible rows
     */
    @Override
    public int getHeight() {
        return rows;
    }

    /**
     * Checks if a specific cell is empty.
     *
     * @param row Visible row index (0-based from top)
     * @param col Column index (0-based from left)
     * @return true if cell is empty and within bounds, false otherwise
     */
    @Override
    public boolean isCellEmpty(int row, int col) {
        if (row < 0 || row >= rows || col < 0 || col >= cols) {
            return false;
        }
        int logicalRow = row + HIDDEN_ROWS;
        return !grid[logicalRow][col].occupied;
    }

    /**
     * Checks if a brick can move to a specified position.
     *
     * @param brick The brick to check
     * @param dx Horizontal movement delta (-1 left, 1 right, 0 none)
     * @param dy Vertical movement delta (1 down, 0 none)
     * @return true if movement is possible without collision, false otherwise
     */
    @Override
    public boolean canMove(BrickRotator brick, int dx, int dy) {
        if (brick == null) return false;
        return !isColliding(currentOffset.x + dx, currentOffset.y + dy, brick.getCurrentShape());
    }

    /**
     * Merges the current brick into the background grid.
     * Called when a brick can no longer move down.
     */
    @Override
    public void mergeBrickToBackground() {
        lockPiece();
    }

    /**
     * Creates and spawns a new brick at the top of the board.
     *
     * @return true if brick was successfully spawned, false if game over
     */
    @Override
    public boolean createNewBrick() {
        return spawnNextBrick();
    }

    /**
     * Adds a brick to the board at its current position.
     * Used for manual brick placement (e.g., testing or power-ups).
     *
     * @param brick The brick to add to the board
     * @throws IllegalArgumentException if brick is null
     */
    @Override
    public void addBrickToBoard(BrickRotator brick) {
        if (brick == null) {
            throw new IllegalArgumentException("Cannot add a null brick to the board.");
        }

        int[][] shape = brick.getCurrentShape();
        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (shape[r][c] != 0) {
                    int logicalRow = currentOffset.y + r;
                    int logicalCol = currentOffset.x + c;

                    if (inBounds(logicalCol, logicalRow)) {
                        grid[logicalRow][logicalCol].occupied = true;
                        grid[logicalRow][logicalCol].typeId = brick.getBrickType();
                    }
                }
            }
        }
    }

    /**
     * Checks for and clears any completed rows.
     * Updates score and returns information about cleared rows.
     *
     * @return ClearRow object with clearing results and new board state
     */
    @Override
    public ClearRow clearRows() {
        List<Integer> fullRows = checkFullLines();

        if (fullRows.isEmpty()) {
            return new ClearRow(0, getVisibleBoardMatrix(), score.getScore(), new ArrayList<>());
        }

        System.out.println("clearRows() called - Found full rows: " + fullRows);

        int[][] beforeMatrix = getVisibleBoardMatrix();
        List<Integer> visualRows = new ArrayList<>();

        // Convert logical rows to visual rows for GUI
        for (Integer logicalRow : fullRows) {
            int visualRow = logicalRow - HIDDEN_ROWS;
            if (visualRow >= 0 && visualRow < DEFAULT_ROWS) {
                visualRows.add(visualRow);
            }
        }

        // Clear from bottom to top
        fullRows.sort(Collections.reverseOrder());

        for (int logicalRowIndex : fullRows) {
            deleteLine(logicalRowIndex);
        }

        int linesCleared = fullRows.size();
        score.addLines(linesCleared);

        System.out.println("Rows cleared: " + linesCleared + ", Score: " + score.getScore());

        return new ClearRow(linesCleared, getVisibleBoardMatrix(), score.getScore(), visualRows);
    }

    /**
     * Gets the score object for the current game.
     *
     * @return Score instance
     */
    @Override
    public Score getScore() {
        return score;
    }

    /**
     * Resets the board to start a new game.
     * Clears all bricks, resets score, and spawns a new brick.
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
     * Gets view data for the current brick (position, shape, ghost position).
     *
     * @return ViewData object for rendering the current brick
     */
    @Override
    public ViewData getViewData() {
        int visualY = currentOffset.y - HIDDEN_ROWS;
        int ghostVisualY = calculateGhostY() - HIDDEN_ROWS;

        return new ViewData(
                currentBrick.getCurrentShape(),
                currentOffset.x,
                Math.max(0, visualY),
                Math.max(0, ghostVisualY),
                currentBrick.getBrickType(),
                false
        );
    }

    /**
     * Gets view data for the next brick preview.
     *
     * @return ViewData object for rendering the next brick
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

    // ==================== Game Mechanics ====================

    /**
     * Adds a garbage line with one empty cell (hole) at the bottom.
     * Used in boss mode to increase difficulty.
     */
    public void addGarbageLine() {
        System.out.println("=== ADDING GARBAGE LINE ===");

        // Check if adding line would cause immediate game over
        for (int col = 0; col < cols; col++) {
            if (grid[HIDDEN_ROWS][col].occupied) {
                System.out.println("Board is full! Garbage line would cause game over");
                return;
            }
        }

        // Shift all rows up
        for (int r = 0; r < grid.length - 1; r++) {
            for (int c = 0; c < cols; c++) {
                grid[r][c].occupied = grid[r + 1][c].occupied;
                grid[r][c].typeId = grid[r + 1][c].typeId;
            }
        }

        // Create new garbage line with one hole
        int hole = random.nextInt(cols);
        for (int c = 0; c < cols; c++) {
            if (c == hole) {
                grid[grid.length - 1][c].occupied = false;
                grid[grid.length - 1][c].typeId = 0;
            } else {
                grid[grid.length - 1][c].occupied = true;
                grid[grid.length - 1][c].typeId = 8; // Garbage block type
            }
        }

        System.out.println("Garbage line added with hole at column: " + hole);
        adjustBrickForRisingBoard();
    }

    /**
     * Adjusts current brick position when board rises (garbage line added).
     */
    private void adjustBrickForRisingBoard() {
        if (currentBrick == null) return;

        if (currentOffset.y > HIDDEN_ROWS) {
            currentOffset.y--;
            System.out.println("Adjusted brick position up to: " + currentOffset.y);
        }

        // Try to prevent collision after adjustment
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

    /**
     * Performs a hard drop (instant placement to lowest possible position).
     *
     * @return true if brick was dropped, false if game not active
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

    /**
     * Updates the board matrix from an external source.
     * Used for board state synchronization.
     *
     * @param newMatrix New board state matrix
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
     * Clears all occupied cells from the board.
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
     * Gets statistics about the current board state.
     *
     * @return BoardStats object with occupancy information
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

    // ==================== Brick Creation ====================

    /**
     * Creates a random brick rotator with all rotation states.
     *
     * @return BrickRotator for a random tetromino type
     */
    private BrickRotator createRandomBrickRotator() {
        List<List<int[][]>> allShapes = new ArrayList<>();

        // I-brick shapes (4 rotations)
        List<int[][]> i = new ArrayList<>();
        i.add(new int[][]{{1,1,1,1}});
        i.add(new int[][]{{1},{1},{1},{1}});
        i.add(new int[][]{{1,1,1,1}});
        i.add(new int[][]{{1},{1},{1},{1}});
        allShapes.add(i);

        // J-brick shapes (4 rotations)
        List<int[][]> j = new ArrayList<>();
        j.add(new int[][]{{2,0,0},{2,2,2}});
        j.add(new int[][]{{2,2},{2,0},{2,0}});
        j.add(new int[][]{{2,2,2},{0,0,2}});
        j.add(new int[][]{{0,2},{0,2},{2,2}});
        allShapes.add(j);

        // L-brick shapes (4 rotations)
        List<int[][]> l = new ArrayList<>();
        l.add(new int[][]{{0,0,3},{3,3,3}});
        l.add(new int[][]{{3,0},{3,0},{3,3}});
        l.add(new int[][]{{3,3,3},{3,0,0}});
        l.add(new int[][]{{3,3},{0,3},{0,3}});
        allShapes.add(l);

        // O-brick shapes (4 identical rotations)
        List<int[][]> o = new ArrayList<>();
        o.add(new int[][]{{4,4},{4,4}});
        o.add(new int[][]{{4,4},{4,4}});
        o.add(new int[][]{{4,4},{4,4}});
        o.add(new int[][]{{4,4},{4,4}});
        allShapes.add(o);

        // S-brick shapes (4 rotations)
        List<int[][]> s = new ArrayList<>();
        s.add(new int[][]{{0,5,5},{5,5,0}});
        s.add(new int[][]{{5,0},{5,5},{0,5}});
        s.add(new int[][]{{0,5,5},{5,5,0}});
        s.add(new int[][]{{5,0},{5,5},{0,5}});
        allShapes.add(s);

        // T-brick shapes (4 rotations)
        List<int[][]> t = new ArrayList<>();
        t.add(new int[][]{{0,6,0},{6,6,6}});
        t.add(new int[][]{{6,0},{6,6},{6,0}});
        t.add(new int[][]{{6,6,6},{0,6,0}});
        t.add(new int[][]{{0,6},{6,6},{0,6}});
        allShapes.add(t);

        // Z-brick shapes (4 rotations)
        List<int[][]> z = new ArrayList<>();
        z.add(new int[][]{{7,7,0},{0,7,7}});
        z.add(new int[][]{{0,7},{7,7},{7,0}});
        z.add(new int[][]{{7,7,0},{0,7,7}});
        z.add(new int[][]{{0,7},{7,7},{7,0}});
        allShapes.add(z);

        int index = random.nextInt(allShapes.size());
        int brickType = index + 1;

        List<int[][]> shapes = allShapes.get(index);

        return new BrickRotator(shapes, brickType);
    }

    // ==================== Collision Detection ====================

    /**
     * Checks if coordinates are within board bounds.
     *
     * @param x Column coordinate
     * @param y Row coordinate (including hidden rows)
     * @return true if coordinates are within bounds, false otherwise
     */
    private boolean inBounds(int x, int y) {
        return x >= 0 && x < cols && y >= 0 && y < grid.length;
    }

    /**
     * Checks if a shape would collide at the specified position.
     *
     * @param x Left position of shape
     * @param y Top position of shape
     * @param shape 2D shape matrix to check
     * @return true if collision would occur, false otherwise
     */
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

    // ==================== Brick Movement ====================

    /**
     * Moves the current brick down by one cell.
     * Locks the brick if it cannot move down further.
     *
     * @return true if brick was moved, false if locked
     */
    @Override
    public boolean moveBrickDown() {
        if (!gameActive) return false;

        if (!isColliding(currentOffset.x, currentOffset.y + 1, currentBrick.getCurrentShape())) {
            currentOffset.y++;
            return true;
        } else {
            lockPiece();
            return false;
        }
    }

    /**
     * Moves the current brick left by one cell.
     *
     * @return true if brick was moved, false if blocked
     */
    @Override
    public boolean moveBrickLeft() {
        if (!gameActive) return false;
        if (!isColliding(currentOffset.x - 1, currentOffset.y, currentBrick.getCurrentShape())) {
            currentOffset.x--;
            return true;
        }
        return false;
    }

    /**
     * Moves the current brick right by one cell.
     *
     * @return true if brick was moved, false if blocked
     */
    @Override
    public boolean moveBrickRight() {
        if (!gameActive) return false;
        if (!isColliding(currentOffset.x + 1, currentOffset.y, currentBrick.getCurrentShape())) {
            currentOffset.x++;
            return true;
        }
        return false;
    }

    // ==================== Rotation System (SRS) ====================

    /**
     * Gets wall kick data for a specific brick type and rotation.
     * Implements the Super Rotation System (SRS).
     *
     * @param brickType Brick type ID (1-7)
     * @param from Current rotation state
     * @param to Target rotation state
     * @return 2D array of [x, y] kick offsets to try
     */
    private int[][] getWallKicks(int brickType, int from, int to) {
        // I-brick special wall kicks
        if (brickType == 1) {
            return new int[][]{
                    {0, 0}, {-1, 0}, {2, 0}, {-1, 0}, {2, 0},
                    {0, 1}, {0, 1},  {0, 1}, {0, -1}, {0, -2}
            };
        }

        // J, L, S, T, Z bricks wall kicks
        if (brickType >= 2 && brickType <= 7) {
            return new int[][]{
                    {0, 0}, {-1, 0}, {-1, 1}, {0, -2}, {-1, -2},
                    {0, 0}, {1, 0},  {1, 1},  {0, -2}, {1, -2},
                    {0, 0}, {1, 0},  {1, -1}, {0, 2},  {1, 2},
                    {0, 0}, {-1, 0}, {-1, -1},{0, 2},  {-1, 2}
            };
        }

        // Default kick table (fallback)
        return new int[][]{
                {0, 0}, {-1, 0}, {1, 0}, {0, -1}, {0, 1}
        };
    }

    /**
     * Rotates the current brick counter-clockwise (left).
     *
     * @return true if rotation was successful, false if blocked
     */
    @Override
    public boolean rotateLeftBrick() {
        if (!gameActive) return false;

        int original = currentBrick.getCurrentShapeIndex();
        int next = (original + currentBrick.getTotalOrientations() - 1) % currentBrick.getTotalOrientations();
        return attemptRotationWithKicks(original, next);
    }

    /**
     * Rotates the current brick clockwise (right).
     *
     * @return true if rotation was successful, false if blocked
     */
    public boolean rotateRightBrick() {
        if (!gameActive) return false;

        int original = currentBrick.getCurrentShapeIndex();
        int next = (original + 1) % currentBrick.getTotalOrientations();
        return attemptRotationWithKicks(original, next);
    }

    /**
     * Attempts rotation with wall kick tests.
     *
     * @param from Original rotation index
     * @param to Target rotation index
     * @return true if rotation succeeded with any kick, false if all kicks failed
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

    // ==================== Brick Spawning ====================

    /**
     * Spawns the next brick at the top of the board.
     *
     * @return true if brick was spawned successfully, false if game over
     */
    private boolean spawnNextBrick() {
        currentBrick = nextBrick;
        nextBrick = createRandomBrickRotator();

        int[][] shape = currentBrick.getCurrentShape();

        // Center the brick horizontally
        int spawnX = (cols - shape[0].length) / 2;
        // Spawn in hidden area
        int spawnY = HIDDEN_ROWS - shape.length;

        if (spawnY < 0) spawnY = 0;

        currentOffset = new Point(spawnX, spawnY);

        // Check if spawn position is already occupied (game over)
        boolean collision = isColliding(spawnX, spawnY, shape);
        if (collision) {
            gameActive = false;
        }
        return !collision;
    }

    /**
     * Calculates the Y position where the brick would land (ghost piece).
     *
     * @return Logical Y coordinate of ghost position
     */
    private int calculateGhostY() {
        int gy = currentOffset.y;
        while (!isColliding(currentOffset.x, gy + 1, currentBrick.getCurrentShape())) {
            gy++;
        }
        return gy;
    }

    /**
     * Locks the current piece into the grid.
     * Transfers brick cells to permanent board cells.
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
    }

    // ==================== Row Management ====================

    /**
     * Checks for completely filled rows.
     *
     * @return List of logical row indices that are full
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
     * Deletes a specific row and shifts all rows above down.
     *
     * @param rowIndex Logical row index to delete
     */
    public void deleteLine(int rowIndex) {
        if (rowIndex < 0 || rowIndex >= grid.length) {
            System.err.println("❌ deleteLine: Invalid row index " + rowIndex +
                    ". Grid length: " + grid.length);
            return;
        }

        System.out.println("Deleting line at logical row: " + rowIndex + " (visual row: " + (rowIndex - HIDDEN_ROWS) + ")");

        // Shift all rows above down by one
        for (int row = rowIndex; row > 0; row--) {
            for (int col = 0; col < cols; col++) {
                grid[row][col].occupied = grid[row - 1][col].occupied;
                grid[row][col].typeId = grid[row - 1][col].typeId;
            }
        }

        // Clear the top row
        for (int col = 0; col < cols; col++) {
            grid[0][col].occupied = false;
            grid[0][col].typeId = 0;
        }

        System.out.println("✓ Line deletion completed for logical row: " + rowIndex);
    }

    /**
     * Checks if a specific row is completely full.
     *
     * @param row Logical row index
     * @return true if row is full, false otherwise
     */
    private boolean isRowFull(int row) {
        for (int c = 0; c < cols; c++) {
            if (!grid[row][c].occupied) return false;
        }
        return true;
    }

    // ==================== Getters ====================

    /**
     * Gets total grid height including hidden rows.
     *
     * @return Total number of rows in grid
     */
    public int getTotalHeight() {
        return grid.length;
    }

    /**
     * Gets the number of hidden rows.
     *
     * @return HIDDEN_ROWS constant
     */
    public static int getHiddenRows() {
        return HIDDEN_ROWS;
    }

    /**
     * Checks if brick can move by specified deltas.
     *
     * @param dx Horizontal delta
     * @param dy Vertical delta
     * @return true if movement possible, false otherwise
     */
    public boolean canMove(int dx, int dy) {
        return !isColliding(currentOffset.x + dx, currentOffset.y + dy, currentBrick.getCurrentShape());
    }

    /**
     * Gets the current brick rotator.
     *
     * @return Current BrickRotator
     */
    public BrickRotator getCurrentBrick() { return currentBrick; }

    /**
     * Gets the current brick offset position.
     *
     * @return Copy of current offset point
     */
    public Point getCurrentBrickOffset() { return new Point(currentOffset); }

    /**
     * Checks if game is over.
     *
     * @return true if game over, false otherwise
     */
    public boolean isGameOver() {
        return !gameActive;
    }

    // ==================== Utility Classes ====================

    /**
     * Statistics container for board analysis.
     */
    public static class BoardStats {
        private final int occupiedCells;
        private final int highestRow;
        private final int totalRows;
        private final int totalCols;

        /**
         * Constructs a BoardStats object with the specified board metrics.
         * @param occupiedCells Number of cells currently occupied on the board
         * @param highestRow The highest row index that contains a brick
         * @param totalRows Total number of rows in the board
         * @param totalCols Total number of columns in the board
         */
        public BoardStats(int occupiedCells, int highestRow, int totalRows, int totalCols) {
            this.occupiedCells = occupiedCells;
            this.highestRow = highestRow;
            this.totalRows = totalRows;
            this.totalCols = totalCols;
        }

        /**
         * Gets the number of occupied cells on the board.
         * @return Number of occupied cells
         */
        public int getOccupiedCells() { return occupiedCells; }

        /**
         * Gets the highest row index that contains a brick.
         * @return Highest row index with content
         */
        public int getHighestRow() { return highestRow; }

        /**
         * Gets the total number of rows in the board.
         * @return Total number of rows
         */
        public int getTotalRows() { return totalRows; }

        /**
         * Gets the total number of columns in the board.
         * @return Total number of columns
         */
        public int getTotalCols() { return totalCols; }

        /**
         * Calculates the percentage of the board that is occupied.
         * @return Occupancy percentage as a decimal (0.0 to 1.0)
         */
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
     * Gets formatted board information string.
     *
     * @return String with board dimensions and statistics
     */
    public String getBoardInfo() {
        BoardStats stats = getBoardStats();
        return String.format(
                "Board: %dx%d (visible: %dx%d + %d hidden rows), %s",
                cols, grid.length, cols, rows, HIDDEN_ROWS, stats.toString()
        );
    }

    // ==================== Testing Methods ====================

    /**
     * Tests the coordinate system conversion between logical and visual rows.
     */
    public void testCoordinateSystem() {
        System.out.println("=== COORDINATE SYSTEM TEST ===");
        System.out.println("Hidden rows: " + HIDDEN_ROWS);
        System.out.println("Total grid rows: " + grid.length);
        System.out.println("Visible rows: " + DEFAULT_ROWS);

        // Fill bottom row
        for (int c = 0; c < cols; c++) {
            grid[grid.length - 1][c].occupied = true;
            grid[grid.length - 1][c].typeId = 1;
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

        // Clean up
        for (int c = 0; c < cols; c++) {
            grid[grid.length - 1][c].occupied = false;
            grid[grid.length - 1][c].typeId = 0;
        }
        System.out.println("=== END COORDINATE TEST ===");
    }

    /**
     * Tests single row clearing functionality.
     */
    public void testRowClearing() {
        System.out.println("=== ROW CLEARING TEST ===");

        int testRow = grid.length - 5;
        for (int c = 0; c < cols; c++) {
            grid[testRow][c].occupied = true;
            grid[testRow][c].typeId = 1;
        }

        System.out.println("Filled row " + testRow + " completely");
        System.out.println("Row " + testRow + " is full: " + isRowFull(testRow));

        List<Integer> fullRows = checkFullLines();
        System.out.println("Full rows found: " + fullRows);

        ClearRow result = clearRows();
        System.out.println("Cleared " + result.getLinesRemoved() + " rows");

        System.out.println("Row " + testRow + " is now full: " + isRowFull(testRow));
        System.out.println("=== END ROW CLEARING TEST ===");
    }

    /**
     * Tests garbage line addition functionality.
     */
    public void testGarbageLine() {
        System.out.println("=== GARBAGE LINE TEST ===");

        int initialOccupied = getBoardStats().getOccupiedCells();
        addGarbageLine();
        int afterOccupied = getBoardStats().getOccupiedCells();
        int garbageBlocksAdded = (cols - 1);

        System.out.println("Initial occupied cells: " + initialOccupied);
        System.out.println("After garbage line occupied cells: " + afterOccupied);
        System.out.println("Expected increase: " + garbageBlocksAdded);
        System.out.println("Actual increase: " + (afterOccupied - initialOccupied));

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

    /**
     * Prints current board state to console.
     */
    public void printBoardState() {
        System.out.println("=== BOARD STATE ===");
        for (int r = 0; r < grid.length; r++) {
            System.out.printf("%2d: ", r);
            for (int c = 0; c < cols; c++) {
                System.out.print(grid[r][c] + " ");
            }
            System.out.println();
        }
        System.out.println("==================");
    }

    /**
     * Tests clearing multiple rows simultaneously.
     */
    public void testMultiRowClearing() {
        System.out.println("=== MULTI ROW CLEARING TEST ===");

        // Fill 3 rows
        for (int fillRow = grid.length - 1; fillRow >= grid.length - 3; fillRow--) {
            for (int c = 0; c < cols; c++) {
                grid[fillRow][c].occupied = true;
                grid[fillRow][c].typeId = 2;
            }
        }

        System.out.println("Rows before clearing:");
        printBoardState();

        ClearRow result = clearRows();

        System.out.println("Lines cleared: " + result.getLinesRemoved());
        System.out.println("Score bonus: " + result.getScoreBonus());

        System.out.println("Rows after clearing:");
        printBoardState();

        System.out.println("=== END TEST ===");
    }

    /**
     * Tests out-of-bounds collision detection.
     */
    public void testOutOfBounds() {
        System.out.println("=== OUT OF BOUNDS TEST ===");

        System.out.println("Testing bounds validation:");
        System.out.println("isCellEmpty(-1, 0): " + isCellEmpty(-1, 0));
        System.out.println("isCellEmpty(20, 0): " + isCellEmpty(20, 0));
        System.out.println("isCellEmpty(0, -1): " + isCellEmpty(0, -1));
        System.out.println("isCellEmpty(0, 10): " + isCellEmpty(0, 10));

        BrickRotator testBrick = createRandomBrickRotator();
        Point originalOffset = currentOffset;

        currentOffset = new Point(-5, -5);
        System.out.println("Brick at (-5, -5) colliding: " +
                isColliding(currentOffset.x, currentOffset.y, testBrick.getCurrentShape()));

        currentOffset = originalOffset;
        System.out.println("=== END OUT OF BOUNDS TEST ===");
    }

    /**
     * Tests brick rotation with wall kicks.
     */
    public void testRotations() {
        System.out.println("=== ROTATION TEST ===");

        BrickRotator brick = getCurrentBrick();
        int originalRotation = brick.getCurrentShapeIndex();

        System.out.println("Original rotation index: " + originalRotation);
        System.out.println("Total orientations: " + brick.getTotalOrientations());

        boolean rotatedLeft = rotateLeftBrick();
        System.out.println("Rotated left: " + rotatedLeft +
                ", new index: " + brick.getCurrentShapeIndex());

        boolean rotatedRight = rotateRightBrick();
        System.out.println("Rotated right: " + rotatedRight +
                ", new index: " + brick.getCurrentShapeIndex());

        System.out.println("=== WALL KICK TEST ===");

        while (moveBrickLeft()) {
        }

        System.out.println("Brick at left wall, attempting rotation...");
        boolean rotationAtWall = rotateLeftBrick();
        System.out.println("Rotation at wall successful: " + rotationAtWall);

        System.out.println("=== END ROTATION TEST ===");
    }

    /**
     * Tests ghost piece calculation.
     */
    public void testGhostPiece() {
        System.out.println("=== GHOST PIECE TEST ===");

        // Clear bottom area
        for (int r = grid.length - 5; r < grid.length; r++) {
            for (int c = 0; c < cols; c++) {
                grid[r][c].occupied = false;
                grid[r][c].typeId = 0;
            }
        }

        int ghostY = calculateGhostY();
        int visualGhostY = ghostY - HIDDEN_ROWS;

        System.out.println("Current brick Y: " + currentOffset.y);
        System.out.println("Ghost Y (logical): " + ghostY);
        System.out.println("Ghost Y (visual): " + visualGhostY);
        System.out.println("Distance to ghost: " + (ghostY - currentOffset.y));

        // Test with floor
        for (int c = 0; c < cols; c++) {
            grid[grid.length - 1][c].occupied = true;
            grid[grid.length - 1][c].typeId = 9;
        }

        int ghostYWithFloor = calculateGhostY();
        System.out.println("Ghost Y with floor: " + ghostYWithFloor);

        // Clean up
        for (int c = 0; c < cols; c++) {
            grid[grid.length - 1][c].occupied = false;
            grid[grid.length - 1][c].typeId = 0;
        }

        System.out.println("=== END GHOST PIECE TEST ===");
    }

    /**
     * Runs all test methods for comprehensive validation.
     */
    public void runAllTests() {
        System.out.println("\n" + "=".repeat(50));
        System.out.println("RUNNING ALL SIMPLEBOARD TESTS");
        System.out.println("=".repeat(50) + "\n");

        testCoordinateSystem();
        System.out.println();

        testOutOfBounds();
        System.out.println();

        testRotations();
        System.out.println();

        testGhostPiece();
        System.out.println();

        testRowClearing();
        System.out.println();

        testMultiRowClearing();
        System.out.println();

        testGarbageLine();

        System.out.println("\n" + "=".repeat(50));
        System.out.println("ALL TESTS COMPLETED");
        System.out.println("=".repeat(50));
    }
}