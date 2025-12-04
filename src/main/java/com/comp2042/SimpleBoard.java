package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import com.comp2042.logic.bricks.BrickRotator;

/**
 * SimpleBoard: Represents the Tetris board and manages pieces, collisions, and row clearing.
 * This class handles the core game logic including piece movement, rotation, collision detection,
 * row clearing, and garbage line functionality for boss mode.
 *
 * <p>The board consists of a grid with hidden rows at the top to allow pieces to spawn
 * above the visible area. The class maintains the game state, score, and provides
 * various operations for game control.</p>
 *
 * @author COMP2042 Team
 * @version 1.0
 * @see Board
 * @see BrickRotator
 * @see Score
 */
public class SimpleBoard implements Board {

    /** Default number of visible rows in the Tetris board */
    public static final int DEFAULT_ROWS = 20;

    /** Default number of columns in the Tetris board */
    public static final int DEFAULT_COLS = 10;

    /** Number of hidden rows above the visible board for piece spawning */
    public static final int HIDDEN_ROWS = 4;

    /** Number of visible rows in the board */
    private final int rows;

    /** Number of columns in the board */
    private final int cols;

    /**
     * Represents a single cell in the Tetris board grid.
     * Each cell stores whether it's occupied and the type of brick it contains.
     */
    public static class Cell {
        /** Flag indicating whether the cell is occupied by a brick */
        public boolean occupied = false;

        /** Type ID of the brick in this cell (1-7 for regular bricks, 8 for garbage) */
        public int typeId = 0;

        /**
         * Default constructor creates an empty cell.
         */
        public Cell() {}

        /**
         * Creates a cell with specified occupancy and type.
         *
         * @param occupied true if the cell is occupied, false otherwise
         * @param typeId the type ID of the brick in this cell
         */
        public Cell(boolean occupied, int typeId) {
            this.occupied = occupied;
            this.typeId = typeId;
        }

        /**
         * Creates a deep copy of this cell.
         *
         * @return a new Cell instance with the same properties as this cell
         */
        public Cell copy() {
            return new Cell(occupied, typeId);
        }

        /**
         * Returns a string representation of the cell.
         *
         * @return "X" if occupied with the typeId, "." if empty
         */
        @Override
        public String toString() {
            return occupied ? String.valueOf(typeId) : ".";
        }
    }

    /** 2D array representing the game board grid including hidden rows */
    private Cell[][] grid;

    /** The currently active falling brick */
    private BrickRotator currentBrick;

    /** The next brick to be spawned */
    private BrickRotator nextBrick;

    /** Current position offset of the falling brick */
    private Point currentOffset;

    /** Score manager for tracking points and lines cleared */
    private final Score score;

    /** Random number generator for brick selection and hole placement */
    private final Random random;

    /** Flag indicating whether the game is currently active */
    private boolean gameActive = true;

    // -------------------------------
    // Constructors
    // -------------------------------

    /**
     * Default constructor creates a board with default dimensions (20x10).
     */
    public SimpleBoard() {
        this(DEFAULT_ROWS, DEFAULT_COLS);
    }

    /**
     * Creates a board with specified dimensions.
     *
     * @param rows number of visible rows in the board
     * @param cols number of columns in the board
     */
    public SimpleBoard(int rows, int cols) {
        this.rows = rows;
        this.cols = cols;

        // Initialize grid with hidden rows
        grid = new Cell[rows + HIDDEN_ROWS][cols];
        for (int r = 0; r < grid.length; r++) {
            for (int c = 0; c < cols; c++) {
                grid[r][c] = new Cell();
            }
        }

        random = new Random();
        score = new Score();

        // Create initial bricks
        nextBrick = createRandomBrickRotator();
        spawnNextBrick();
    }

    // ============================
    // Board Interface Implementation
    // ============================

    /**
     * Gets the current board matrix for rendering.
     * Returns a 2D array where 0 = empty, 1-7 = brick types, 8 = garbage block.
     * Includes both visible and hidden rows.
     *
     * @return 2D array representation of the entire board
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
     * Gets the visible board matrix (excluding hidden rows).
     * This returns a 20x10 matrix where index [0][0] corresponds to the TOP VISIBLE ROW.
     *
     * @return 2D array representation of only the visible portion of the board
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
     * Gets the board width (number of columns).
     *
     * @return number of columns in the board
     */
    @Override
    public int getWidth() {
        return cols;
    }

    /**
     * Gets the board height (number of visible rows).
     *
     * @return number of visible rows in the board
     */
    @Override
    public int getHeight() {
        return rows;
    }

    /**
     * Checks if a specific cell in the visible board is empty.
     *
     * @param row visual row index (0-19)
     * @param col column index (0-9)
     * @return true if the cell is empty, false if occupied or out of bounds
     */
    @Override
    public boolean isCellEmpty(int row, int col) {
        if (row < 0 || row >= rows || col < 0 || col >= cols) {
            return false; // Out of bounds cells are not empty
        }
        int logicalRow = row + HIDDEN_ROWS;
        return !grid[logicalRow][col].occupied;
    }

    /**
     * Checks if the current brick can move in the specified direction.
     *
     * @param brick the brick to check movement for
     * @param dx horizontal movement delta
     * @param dy vertical movement delta
     * @return true if the brick can move without collision, false otherwise
     */
    @Override
    public boolean canMove(BrickRotator brick, int dx, int dy) {
        if (brick == null) return false;
        return !isColliding(currentOffset.x + dx, currentOffset.y + dy, brick.getCurrentShape());
    }

    /**
     * Merges the current brick to the background (locks it in place).
     * This is part of the piece locking process.
     */
    @Override
    public void mergeBrickToBackground() {
        lockPiece();
    }

    /**
     * Creates and spawns a new brick.
     *
     * @return true if the brick was successfully spawned, false if spawning caused game over
     */
    @Override
    public boolean createNewBrick() {
        return spawnNextBrick();
    }

    /**
     * Adds a brick directly to the board in its current position.
     * Updates the board state matrix accordingly.
     *
     * @param brick the brick to add to the board
     * @throws IllegalArgumentException if brick is null
     */
    @Override
    public void addBrickToBoard(BrickRotator brick) {
        if (brick == null) {
            throw new IllegalArgumentException("Cannot add a null brick to the board.");
        }

        int[][] shape = brick.getCurrentShape();
        // Place brick at the current offset position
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
     * Clears any completed rows from the board.
     * Returns information about the cleared rows including before/after state.
     *
     * @return ClearRow object containing details about the row clearing operation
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
     * Gets the current score object.
     *
     * @return Score object containing current score and statistics
     */
    @Override
    public Score getScore() {
        return score;
    }

    /**
     * Starts a new game by resetting the board, score, and bricks.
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
     * Gets view data for the current brick with VISUAL coordinates.
     * The Y coordinate returned here is in VISUAL space (0-19).
     *
     * @return ViewData object containing brick information for rendering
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
     * Gets view data for the next brick.
     *
     * @return ViewData object containing next brick information for rendering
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
     * Adds a garbage line from the bottom (boss attack).
     * Creates a line with one random hole and shifts the entire board up.
     * Adjusts the current brick position to compensate for the rising board.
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
     * Adjusts current brick position when board rises due to garbage line.
     * Moves the brick up by one row to compensate for the rising board.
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
     * Performs a hard drop of the current brick.
     * Drops the brick immediately to the lowest possible position without collision.
     *
     * @return true if the brick was dropped any distance, false otherwise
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
     * Updates the board matrix from an external source (for synchronization).
     *
     * @param newMatrix the new board matrix to apply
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
     * Clears the entire board matrix (sets all cells to empty).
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
     * Gets board statistics including occupancy and height information.
     *
     * @return BoardStats object containing various board statistics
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
     * Creates a random brick rotator with consistent type IDs.
     *
     * @return new BrickRotator instance with random shape and type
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

    /**
     * Checks if a coordinate is within the bounds of the board.
     *
     * @param x column coordinate
     * @param y row coordinate
     * @return true if the coordinate is within bounds, false otherwise
     */
    private boolean inBounds(int x, int y) {
        return x >= 0 && x < cols && y >= 0 && y < grid.length;
    }

    /**
     * Checks if a brick shape would collide at the specified position.
     *
     * @param x horizontal position
     * @param y vertical position
     * @param shape brick shape matrix to check
     * @return true if the shape would collide with board boundaries or occupied cells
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

    // ============================
    // Movement Methods
    // ============================

    /**
     * Moves the current brick down by one cell.
     * If the brick cannot move down, it is locked in place.
     *
     * @return true if the brick was moved, false if it was locked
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

    /**
     * Moves the current brick left by one cell.
     *
     * @return true if the brick was moved, false if movement would cause collision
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
     * @return true if the brick was moved, false if movement would cause collision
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

    // ============================
    // Enhanced Rotation Logic with Proper Wall Kicks
    // ============================

    /**
     * Gets wall kick offsets for rotation attempts.
     * Different brick types have different wall kick tables.
     *
     * @param brickType type of the brick (1-7)
     * @param from current rotation index
     * @param to target rotation index
     * @return 2D array of [x, y] offset pairs to try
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

    /**
     * Rotates the current brick counter-clockwise (left).
     * Uses wall kicks to attempt rotation even near walls.
     *
     * @return true if rotation was successful, false otherwise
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
     * Uses wall kicks to attempt rotation even near walls.
     *
     * @return true if rotation was successful, false otherwise
     */
    public boolean rotateRightBrick() {
        if (!gameActive) return false;

        int original = currentBrick.getCurrentShapeIndex();
        int next = (original + 1) % currentBrick.getTotalOrientations();
        return attemptRotationWithKicks(original, next);
    }

    /**
     * Attempts to rotate the brick with wall kick offsets.
     *
     * @param from current rotation index
     * @param to target rotation index
     * @return true if rotation was successful with any kick offset, false otherwise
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
     * Spawns the next brick and prepares a new next brick.
     *
     * @return true if the brick was successfully spawned, false if spawning caused game over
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

    /**
     * Calculates the ghost position (where the brick would land if dropped).
     *
     * @return logical Y coordinate of the ghost position
     */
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
     * Locks the current piece onto the board.
     * This method places the brick's cells into the grid as occupied cells.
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
     * Checks for full rows in the entire board (including hidden rows).
     *
     * @return list of logical row indices that are completely filled (0-23)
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
     * Deletes a specific row and shifts all rows above it down.
     * Fixed array index out of bounds issue.
     *
     * @param rowIndex logical row index to delete (0-23 for 20+4 hidden rows)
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
     * Checks if a specific row is completely filled.
     *
     * @param row logical row index to check
     * @return true if every cell in the row is occupied, false otherwise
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
     * Gets total board height including hidden rows.
     *
     * @return total number of rows in the grid (visible + hidden)
     */
    public int getTotalHeight() {
        return grid.length;
    }

    /**
     * Gets number of hidden rows.
     *
     * @return HIDDEN_ROWS constant value
     */
    public static int getHiddenRows() {
        return HIDDEN_ROWS;
    }

    /**
     * Checks if the current brick can move in the specified direction.
     *
     * @param dx horizontal movement delta
     * @param dy vertical movement delta
     * @return true if the brick can move without collision, false otherwise
     */
    public boolean canMove(int dx, int dy) {
        return !isColliding(currentOffset.x + dx, currentOffset.y + dy, currentBrick.getCurrentShape());
    }

    /**
     * Gets the current falling brick.
     *
     * @return current BrickRotator instance
     */
    public BrickRotator getCurrentBrick() { return currentBrick; }

    /**
     * Gets the current brick offset position.
     *
     * @return new Point instance with current brick position
     */
    public Point getCurrentBrickOffset() { return new Point(currentOffset); }

    /**
     * Checks if the game is over (spawn collision occurred).
     *
     * @return true if game over condition is met, false otherwise
     */
    public boolean isGameOver() {
        return !gameActive;
    }

    // ============================
    // Board Statistics Inner Class
    // ============================

    /**
     * Inner class to represent board statistics.
     * Provides information about board occupancy and height.
     */
    public static class BoardStats {
        /** Number of occupied cells in the board */
        private final int occupiedCells;

        /** Highest row index that contains an occupied cell */
        private final int highestRow;

        /** Total number of rows in the board (including hidden rows) */
        private final int totalRows;

        /** Total number of columns in the board */
        private final int totalCols;

        /**
         * Creates a new BoardStats instance.
         *
         * @param occupiedCells number of occupied cells
         * @param highestRow highest row with occupied cells
         * @param totalRows total number of rows
         * @param totalCols total number of columns
         */
        public BoardStats(int occupiedCells, int highestRow, int totalRows, int totalCols) {
            this.occupiedCells = occupiedCells;
            this.highestRow = highestRow;
            this.totalRows = totalRows;
            this.totalCols = totalCols;
        }

        /** @return number of occupied cells */
        public int getOccupiedCells() { return occupiedCells; }

        /** @return highest row with occupied cells */
        public int getHighestRow() { return highestRow; }

        /** @return total number of rows */
        public int getTotalRows() { return totalRows; }

        /** @return total number of columns */
        public int getTotalCols() { return totalCols; }

        /**
         * Calculates occupancy percentage.
         *
         * @return percentage of cells that are occupied (0.0 to 100.0)
         */
        public double getOccupancyPercentage() {
            return (double) occupiedCells / (totalRows * totalCols) * 100.0;
        }

        /**
         * Returns a string representation of the board statistics.
         *
         * @return formatted string with board statistics
         */
        @Override
        public String toString() {
            return String.format("BoardStats{occupied=%d/%d (%.1f%%), highestRow=%d}",
                    occupiedCells, totalRows * totalCols, getOccupancyPercentage(), highestRow);
        }
    }

    /**
     * Gets detailed board information as a formatted string.
     *
     * @return string containing board dimensions and statistics
     */
    public String getBoardInfo() {
        BoardStats stats = getBoardStats();
        return String.format(
                "Board: %dx%d (visible: %dx%d + %d hidden rows), %s",
                cols, grid.length, cols, rows, HIDDEN_ROWS, stats.toString()
        );
    }

    // ============================
    // TEST METHODS
    // ============================

    /**
     * Tests the coordinate system to verify logical vs visual row mapping.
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
     * Tests row clearing functionality.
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
     * Tests garbage line functionality.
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

    /**
     * Prints the current board state for debugging purposes.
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

        // Ensure multiple rows are filled
        for (int fillRow = grid.length - 1; fillRow >= grid.length - 3; fillRow--) {
            for (int c = 0; c < cols; c++) {
                grid[fillRow][c].occupied = true;
                grid[fillRow][c].typeId = 2; // Arbitrary type
            }
        }

        System.out.println("Rows before clearing:");
        printBoardState();

        // Clear rows
        ClearRow result = clearRows();

        System.out.println("Lines cleared: " + result.getLinesRemoved());
        System.out.println("Score bonus: " + result.getScoreBonus());

        System.out.println("Rows after clearing:");
        printBoardState();

        System.out.println("=== END TEST ===");
    }

    /**
     * Tests out-of-bounds behavior for brick placement.
     */
    public void testOutOfBounds() {
        System.out.println("=== OUT OF BOUNDS TEST ===");

        // Test 1: Check bounds validation
        System.out.println("Testing bounds validation:");
        System.out.println("isCellEmpty(-1, 0): " + isCellEmpty(-1, 0));
        System.out.println("isCellEmpty(20, 0): " + isCellEmpty(20, 0));
        System.out.println("isCellEmpty(0, -1): " + isCellEmpty(0, -1));
        System.out.println("isCellEmpty(0, 10): " + isCellEmpty(0, 10));

        // Test 2: Attempt to place brick at out-of-bounds position
        BrickRotator testBrick = createRandomBrickRotator();
        Point originalOffset = currentOffset;

        // Try to move brick to invalid position
        currentOffset = new Point(-5, -5);
        System.out.println("Brick at (-5, -5) colliding: " +
                isColliding(currentOffset.x, currentOffset.y, testBrick.getCurrentShape()));

        // Reset offset
        currentOffset = originalOffset;
        System.out.println("=== END OUT OF BOUNDS TEST ===");
    }

    /**
     * Tests brick rotations with collision detection.
     */
    public void testRotations() {
        System.out.println("=== ROTATION TEST ===");

        // Get current brick state
        BrickRotator brick = getCurrentBrick();
        int originalRotation = brick.getCurrentShapeIndex();

        System.out.println("Original rotation index: " + originalRotation);
        System.out.println("Total orientations: " + brick.getTotalOrientations());

        // Test rotate left
        boolean rotatedLeft = rotateLeftBrick();
        System.out.println("Rotated left: " + rotatedLeft +
                ", new index: " + brick.getCurrentShapeIndex());

        // Test rotate right
        boolean rotatedRight = rotateRightBrick();
        System.out.println("Rotated right: " + rotatedRight +
                ", new index: " + brick.getCurrentShapeIndex());

        // Test wall kicks by trying to rotate when against wall
        System.out.println("=== WALL KICK TEST ===");

        // Move brick to left wall
        while (moveBrickLeft()) {
            // Keep moving left until at wall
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

        // Clear some space for testing
        for (int r = grid.length - 5; r < grid.length; r++) {
            for (int c = 0; c < cols; c++) {
                grid[r][c].occupied = false;
                grid[r][c].typeId = 0;
            }
        }

        // Calculate ghost position
        int ghostY = calculateGhostY();
        int visualGhostY = ghostY - HIDDEN_ROWS;

        System.out.println("Current brick Y: " + currentOffset.y);
        System.out.println("Ghost Y (logical): " + ghostY);
        System.out.println("Ghost Y (visual): " + visualGhostY);
        System.out.println("Distance to ghost: " + (ghostY - currentOffset.y));

        // Create a floor and recalculate
        for (int c = 0; c < cols; c++) {
            grid[grid.length - 1][c].occupied = true;
            grid[grid.length - 1][c].typeId = 9;
        }

        int ghostYWithFloor = calculateGhostY();
        System.out.println("Ghost Y with floor: " + ghostYWithFloor);

        // Clear the floor
        for (int c = 0; c < cols; c++) {
            grid[grid.length - 1][c].occupied = false;
            grid[grid.length - 1][c].typeId = 0;
        }

        System.out.println("=== END GHOST PIECE TEST ===");
    }

    /**
     * Runs all test methods in sequence for comprehensive testing.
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