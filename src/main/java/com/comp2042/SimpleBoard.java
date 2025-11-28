package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.comp2042.logic.bricks.BrickRotator;

/**
 * SimpleBoard implementation for Tetris.
 */
public class SimpleBoard implements Board {

    public static final int DEFAULT_ROWS = 20;
    public static final int DEFAULT_COLS = 10;
    private static final int HIDDEN_ROWS = 4;

    private final int rows;
    private final int cols;

    private BrickRotator currentBrick;
    private BrickRotator nextBrick;

    private int[][] currentGameMatrix;
    private Point currentOffset;

    private final Score score;
    private final Random random;

    public SimpleBoard() {
        this(DEFAULT_ROWS, DEFAULT_COLS);
    }

    public SimpleBoard(int rows, int cols) {
        this.rows = rows;
        this.cols = cols;
        this.random = new Random();
        this.score = new Score();
        this.currentGameMatrix = new int[rows + HIDDEN_ROWS][cols];
        this.nextBrick = createRandomBrickRotator();
        spawnNextBrick();
    }

    /* ====================
       BRICK FACTORY
    ==================== */
    private BrickRotator createRandomBrickRotator() {
        List<List<int[][]>> allShapes = new ArrayList<>();

        // O
        List<int[][]> oPiece = new ArrayList<>();
        oPiece.add(new int[][]{{1,1},{1,1}});
        allShapes.add(oPiece);

        // I
        List<int[][]> iPiece = new ArrayList<>();
        iPiece.add(new int[][]{{0,0,0,0},{2,2,2,2},{0,0,0,0},{0,0,0,0}});
        iPiece.add(new int[][]{{0,2},{0,2},{0,2},{0,2}});
        allShapes.add(iPiece);

        // T
        List<int[][]> tPiece = new ArrayList<>();
        tPiece.add(new int[][]{{0,3,0},{3,3,3}});
        tPiece.add(new int[][]{{3,0},{3,3},{3,0}});
        tPiece.add(new int[][]{{3,3,3},{0,3,0}});
        tPiece.add(new int[][]{{0,3},{3,3},{0,3}});
        allShapes.add(tPiece);

        // S
        List<int[][]> sPiece = new ArrayList<>();
        sPiece.add(new int[][]{{0,4,4},{4,4,0}});
        sPiece.add(new int[][]{{4,0},{4,4},{0,4}});
        allShapes.add(sPiece);

        // Z
        List<int[][]> zPiece = new ArrayList<>();
        zPiece.add(new int[][]{{5,5,0},{0,5,5}});
        zPiece.add(new int[][]{{0,5},{5,5},{5,0}});
        allShapes.add(zPiece);

        // J
        List<int[][]> jPiece = new ArrayList<>();
        jPiece.add(new int[][]{{6,0,0},{6,6,6}});
        jPiece.add(new int[][]{{6,6},{6,0},{6,0}});
        jPiece.add(new int[][]{{6,6,6},{0,0,6}});
        jPiece.add(new int[][]{{0,6},{0,6},{6,6}});
        allShapes.add(jPiece);

        // L
        List<int[][]> lPiece = new ArrayList<>();
        lPiece.add(new int[][]{{0,0,7},{7,7,7}});
        lPiece.add(new int[][]{{7,0},{7,0},{7,7}});
        lPiece.add(new int[][]{{7,7,7},{7,0,0}});
        lPiece.add(new int[][]{{7,7},{0,7},{0,7}});
        allShapes.add(lPiece);

        int randomIndex = random.nextInt(allShapes.size());
        int typeId = randomIndex + 1;
        return new BrickRotator(allShapes.get(randomIndex), typeId);
    }

    private int getShapeWidth(int[][] shape) {
        int w = 0;
        for (int[] row : shape)
            if (row != null && row.length > w)
                w = row.length;
        return w;
    }

    /* ====================
       COLLISION
    ==================== */
    private boolean isColliding(int x, int y, int[][] shape) {
        if (shape == null) return false;
        int boardRows = currentGameMatrix.length;
        int boardCols = currentGameMatrix[0].length;

        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (shape[r][c] == 0) continue;

                int br = y + r;
                int bc = x + c;

                if (bc < 0 || bc >= boardCols) return true;
                if (br >= boardRows) return true;
                if (br >= 0 && currentGameMatrix[br][bc] > 0) return true;
            }
        }
        return false;
    }

    /* ====================
       MOVEMENT
    ==================== */
    @Override
    public boolean canMove(BrickRotator brick, int dx, int dy) {
        return currentBrick != null &&
                !isColliding(currentOffset.x + dx, currentOffset.y + dy, brick.getCurrentShape());
    }

    public boolean moveBrickDown() {
        if (currentBrick == null) return false;
        int newY = currentOffset.y + 1;
        if (!isColliding(currentOffset.x, newY, currentBrick.getCurrentShape())) {
            currentOffset.y = newY;
            return true;
        }
        return false;
    }

    public boolean moveBrickLeft() {
        if (currentBrick == null) return false;
        int nx = currentOffset.x - 1;
        if (!isColliding(nx, currentOffset.y, currentBrick.getCurrentShape())) {
            currentOffset.x = nx;
            return true;
        }
        return false;
    }

    public boolean moveBrickRight() {
        if (currentBrick == null) return false;
        int nx = currentOffset.x + 1;
        if (!isColliding(nx, currentOffset.y, currentBrick.getCurrentShape())) {
            currentOffset.x = nx;
            return true;
        }
        return false;
    }

    /* ====================
       ROTATION
    ==================== */
    private int[][] getWallKicks(int brickType, int from, int to) {
        return new int[][]{{0,0},{-1,0},{1,0},{0,-1},{0,1}};
    }

    public boolean rotateLeftBrick() {
        if (currentBrick == null) return false;
        int original = currentBrick.getCurrentShapeIndex();
        int next = (original + 3) % currentBrick.getTotalOrientations();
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
        if (currentBrick == null) return false;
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

    /* ====================
       SPAWN BRICKS
    ==================== */
    private boolean spawnNextBrick() {
        currentBrick = nextBrick;
        nextBrick = createRandomBrickRotator();

        int[][] shape = currentBrick.getCurrentShape();
        int w = getShapeWidth(shape);
        int spawnX = Math.max(0, Math.min(cols - w, cols / 2 - w / 2));
        int spawnY = HIDDEN_ROWS - shape.length;

        currentOffset = new Point(spawnX, spawnY);

        if (isColliding(spawnX, spawnY, shape)) {
            return false; // game over
        }

        return true;
    }

    @Override
    public boolean createNewBrick() {
        return spawnNextBrick();
    }

    /* ====================
       GHOST PIECE
    ==================== */
    private int calculateGhostY() {
        if (currentBrick == null) return 0;
        int gy = currentOffset.y;
        int[][] shape = currentBrick.getCurrentShape();
        while (!isColliding(currentOffset.x, gy + 1, shape)) gy++;
        return gy;
    }

    @Override
    public ViewData getViewData() {
        if (currentBrick == null) return null;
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
        if (nextBrick == null) return null;
        return new ViewData(nextBrick.getCurrentShape(), 0, 0, 0, nextBrick.getBrickType(), false);
    }

    @Override
    public int[][] getBoardMatrix() { return currentGameMatrix; }

    /* ====================
       LOCK PIECE
    ==================== */
    private void lockPiece() {
        if (currentBrick == null) return;
        int[][] shape = currentBrick.getCurrentShape();
        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[r].length; c++) {
                if (shape[r][c] == 0) continue;
                int br = currentOffset.y + r;
                int bc = currentOffset.x + c;
                if (br >= 0 && br < currentGameMatrix.length && bc >= 0 && bc < cols)
                    currentGameMatrix[br][bc] = shape[r][c];
            }
        }
    }

    @Override
    public void mergeBrickToBackground() { lockPiece(); }

    /* ====================
       ROW CLEARING
    ==================== */
    @Override
    public ClearRow clearRows() {
        int cleared = 0;
        List<Integer> clearedRows = new ArrayList<>();

        for (int r = currentGameMatrix.length - 1; r >= 0; r--) {
            if (isRowFull(r)) {
                removeRow(r);
                cleared++;
                clearedRows.add(r);
                r++; // shift correction
            }
        }

        return new ClearRow(cleared, currentGameMatrix, score.getScore(), clearedRows);
    }

    private boolean isRowFull(int row) {
        for (int c = 0; c < cols; c++) if (currentGameMatrix[row][c] == 0) return false;
        return true;
    }

    private void removeRow(int row) {
        for (int r = row; r > 0; r--) System.arraycopy(currentGameMatrix[r-1], 0, currentGameMatrix[r], 0, cols);
        for (int c = 0; c < cols; c++) currentGameMatrix[0][c] = 0;
    }

    /* ====================
       GAME CONTROL
    ==================== */
    @Override
    public Score getScore() { return score; }

    @Override
    public void newGame() {
        currentGameMatrix = new int[rows + HIDDEN_ROWS][cols];
        score.reset();
        nextBrick = createRandomBrickRotator();
        spawnNextBrick();
    }

    @Override
    public boolean isCellEmpty(int row, int col) {
        int realRow = row + HIDDEN_ROWS;
        return realRow >= 0 && realRow < currentGameMatrix.length &&
                col >= 0 && col < cols &&
                currentGameMatrix[realRow][col] == 0;
    }

    @Override
    public int getWidth() { return cols; }
    @Override
    public int getHeight() { return rows; }

    @Override
    public void addBrickToBoard(BrickRotator brick) { mergeBrickToBackground(); }

    public BrickRotator getCurrentBrick() { return currentBrick; }
    public Point getCurrentBrickOffset() { return currentOffset == null ? new Point(0,0) : new Point(currentOffset); }
}
