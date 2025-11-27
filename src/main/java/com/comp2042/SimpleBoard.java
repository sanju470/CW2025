package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.comp2042.logic.bricks.BrickRotator;

/**
 * SimpleBoard implementation for Tetris.
 * Handles piece generation, movement, rotation, collision,
 * row clearing, scoring, ghost piece logic, and power-ups.
 */
public class SimpleBoard implements Board {

    public static final int DEFAULT_ROWS = 20;
    public static final int DEFAULT_COLS = 10;
    private static final int HIDDEN_ROWS = 4;

    private final int rows; // visible rows
    private final int cols; // columns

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

    /* =========================
       Brick Factory
    ========================= */
    private BrickRotator createRandomBrickRotator() {
        List<List<int[][]>> allShapes = new ArrayList<>();

        // O
        List<int[][]> oPiece = new ArrayList<>();
        oPiece.add(new int[][]{{1, 1}, {1, 1}});
        allShapes.add(oPiece);

        // I
        List<int[][]> iPiece = new ArrayList<>();
        iPiece.add(new int[][]{{0, 0, 0, 0}, {2, 2, 2, 2}, {0, 0, 0, 0}, {0, 0, 0, 0}});
        iPiece.add(new int[][]{{0, 2}, {0, 2}, {0, 2}, {0, 2}});
        allShapes.add(iPiece);

        // T
        List<int[][]> tPiece = new ArrayList<>();
        tPiece.add(new int[][]{{0, 3, 0}, {3, 3, 3}});
        tPiece.add(new int[][]{{3, 0}, {3, 3}, {3, 0}});
        tPiece.add(new int[][]{{3, 3, 3}, {0, 3, 0}});
        tPiece.add(new int[][]{{0, 3}, {3, 3}, {0, 3}});
        allShapes.add(tPiece);

        // S
        List<int[][]> sPiece = new ArrayList<>();
        sPiece.add(new int[][]{{0, 4, 4}, {4, 4, 0}});
        sPiece.add(new int[][]{{4, 0}, {4, 4}, {0, 4}});
        allShapes.add(sPiece);

        // Z
        List<int[][]> zPiece = new ArrayList<>();
        zPiece.add(new int[][]{{5, 5, 0}, {0, 5, 5}});
        zPiece.add(new int[][]{{0, 5}, {5, 5}, {5, 0}});
        allShapes.add(zPiece);

        // J
        List<int[][]> jPiece = new ArrayList<>();
        jPiece.add(new int[][]{{6, 0, 0}, {6, 6, 6}});
        jPiece.add(new int[][]{{6, 6}, {6, 0}, {6, 0}});
        jPiece.add(jPiece.get(0)); // repeat pattern if needed
        allShapes.add(jPiece);

        // L
        List<int[][]> lPiece = new ArrayList<>();
        lPiece.add(new int[][]{{0, 0, 7}, {7, 7, 7}});
        lPiece.add(new int[][]{{7, 0}, {7, 0}, {7, 7}});
        lPiece.add(lPiece.get(0));
        allShapes.add(lPiece);

        int randomIndex = random.nextInt(allShapes.size());
        int typeId = randomIndex + 1; // 1–7
        return new BrickRotator(allShapes.get(randomIndex), typeId);
    }

    /* =========================
       Helpers
    ========================= */
    private int getShapeWidth(int[][] shape) {
        int w = 0;
        for (int r = 0; r < shape.length; r++) {
            if (shape[r] != null && shape[r].length > w) w = shape[r].length;
        }
        return w;
    }

    private int getTotalRows() {
        return rows + HIDDEN_ROWS;
    }

    /* =========================
       Collision Detection
    ========================= */
    private boolean isColliding(int x, int y, int[][] shape) {
        int boardRows = currentGameMatrix.length;
        int boardCols = currentGameMatrix[0].length;

        for (int r = 0; r < shape.length; r++) {
            int rowLen = shape[r] == null ? 0 : shape[r].length;
            for (int c = 0; c < rowLen; c++) {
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

    /* =========================
       Movement
    ========================= */
    public boolean canMove(BrickRotator brick, int dx, int dy) {
        if (currentBrick == null || currentOffset == null) return false;
        return !isColliding(currentOffset.x + dx, currentOffset.y + dy, currentBrick.getCurrentShape());
    }

    public boolean moveBrickDown() {
        if (currentBrick == null || currentOffset == null) return false;
        int newY = currentOffset.y + 1;
        if (!isColliding(currentOffset.x, newY, currentBrick.getCurrentShape())) {
            currentOffset.y = newY;
            return true;
        }
        return false;
    }

    public boolean moveBrickLeft() {
        if (currentBrick == null || currentOffset == null) return false;
        int newX = currentOffset.x - 1;
        if (!isColliding(newX, currentOffset.y, currentBrick.getCurrentShape())) {
            currentOffset.x = newX;
            return true;
        }
        return false;
    }

    public boolean moveBrickRight() {
        if (currentBrick == null || currentOffset == null) return false;
        int newX = currentOffset.x + 1;
        if (!isColliding(newX, currentOffset.y, currentBrick.getCurrentShape())) {
            currentOffset.x = newX;
            return true;
        }
        return false;
    }

    /* =========================
       Rotation
    ========================= */
    public boolean rotateLeftBrick() {
        if (currentBrick == null || currentOffset == null) return false;

        int originalIndex = currentBrick.getCurrentShapeIndex();
        int nextIndex = (originalIndex + 3) % currentBrick.getTotalOrientations();
        int[][] rotated = currentBrick.getShape(nextIndex);

        int[][] kicks = getWallKicks(currentBrick.getBrickType(), originalIndex, nextIndex);

        for (int[] k : kicks) {
            int nx = currentOffset.x + k[0];
            int ny = currentOffset.y + k[1];
            if (!isColliding(nx, ny, rotated)) {
                currentOffset.x = nx;
                currentOffset.y = ny;
                currentBrick.setCurrentShape(nextIndex);
                return true;
            }
        }
        return false;
    }

    public boolean rotateRightBrick() {
        if (currentBrick == null || currentOffset == null) return false;

        int originalIndex = currentBrick.getCurrentShapeIndex();
        int nextIndex = (originalIndex + 1) % currentBrick.getTotalOrientations();
        int[][] rotated = currentBrick.getShape(nextIndex);

        int[][] kicks = getWallKicks(currentBrick.getBrickType(), originalIndex, nextIndex);

        for (int[] k : kicks) {
            int nx = currentOffset.x + k[0];
            int ny = currentOffset.y + k[1];
            if (!isColliding(nx, ny, rotated)) {
                currentOffset.x = nx;
                currentOffset.y = ny;
                currentBrick.setCurrentShape(nextIndex);
                return true;
            }
        }
        return false;
    }

    private int[][] getWallKicks(int brickType, int from, int to) {
        // Simple wall kick logic; can be expanded for SRS if needed
        return new int[][]{{0,0},{-1,0},{1,0},{0,-1},{0,1}};
    }

    /* =========================
       Spawn / Next Brick
    ========================= */
    private boolean spawnNextBrick() {
        currentBrick = nextBrick;
        int[][] shape = currentBrick.getCurrentShape();
        int shapeW = getShapeWidth(shape);
        int spawnX = Math.max(0, Math.min(cols - shapeW, cols / 2 - shapeW / 2));
        int spawnY = HIDDEN_ROWS - shape.length;
        currentOffset = new Point(spawnX, spawnY);

        int[][] nudges = {{0,0},{-1,0},{1,0},{-2,0},{2,0}};
        for (int[] n : nudges) {
            int nx = spawnX + n[0];
            int ny = spawnY + n[1];
            if (!isColliding(nx, ny, shape)) {
                currentOffset.x = nx;
                currentOffset.y = ny;
                generateNextBrick();
                return true;
            }
        }

        generateNextBrick();
        return false;
    }

    private void generateNextBrick() {
        nextBrick = createRandomBrickRotator();
    }

    public boolean createNewBrick() {
        return spawnNextBrick();
    }

    /* =========================
       Ghost Piece
    ========================= */
    private int calculateGhostY() {
        if (currentBrick == null || currentOffset == null) return 0;
        int gy = currentOffset.y;
        int[][] shape = currentBrick.getCurrentShape();
        while (!isColliding(currentOffset.x, gy + 1, shape)) gy++;
        return gy;
    }

    @Override
    public ViewData getViewData() {
        if (currentBrick == null || currentOffset == null) return null;
        int ghostY = calculateGhostY();
        return new ViewData(currentBrick.getCurrentShape(), currentOffset.x, currentOffset.y, ghostY, currentBrick.getBrickType(), false);
    }

    @Override
    public ViewData getNextBrickViewData() {
        if (nextBrick == null) return null;
        return new ViewData(nextBrick.getCurrentShape(), 0, 0, 0, nextBrick.getBrickType(), false);
    }

    @Override
    public int[][] getBoardMatrix() {
        return currentGameMatrix;
    }

    public BrickRotator getCurrentBrick() {
        return currentBrick;
    }

    public Point getCurrentBrickOffset() {
        return currentOffset == null ? new Point(0,0) : new Point(currentOffset);
    }

    /* =========================
       Lock / Merge
    ========================= */
    public void lockPiece() {
        if (currentBrick == null || currentOffset == null) return;
        int[][] shape = currentBrick.getCurrentShape();
        for (int r = 0; r < shape.length; r++) {
            int rowLen = shape[r] == null ? 0 : shape[r].length;
            for (int c = 0; c < rowLen; c++) {
                if (shape[r][c] == 0) continue;
                int br = currentOffset.y + r;
                int bc = currentOffset.x + c;
                if (br >= 0 && br < currentGameMatrix.length && bc >= 0 && bc < cols)
                    currentGameMatrix[br][bc] = shape[r][c];
            }
        }
    }

    @Override
    public void mergeBrickToBackground() {
        lockPiece();
    }

    /* =========================
       Clear Rows
    ========================= */
    @Override
    public ClearRow clearRows() {
        int cleared = 0;
        List<Integer> clearedRows = new ArrayList<>();

        for (int r = currentGameMatrix.length - 1; r >= 0; r--) {
            if (isRowFull(r)) {
                removeRow(r);
                clearedRows.add(r);
                cleared++;
                r++; // stay on same row index after shifting
            }
        }

        int points = switch (cleared) {
            case 1 -> 100;
            case 2 -> 300;
            case 3 -> 500;
            case 4 -> 800;
            default -> cleared * 200;
        };

        score.addLines(cleared);
        score.add(points);

        return new ClearRow(cleared, currentGameMatrix, points, clearedRows);
    }

    private boolean isRowFull(int row) {
        for (int c = 0; c < cols; c++) if (currentGameMatrix[row][c] == 0) return false;
        return true;
    }

    private void removeRow(int row) {
        for (int r = row; r > 0; r--) {
            System.arraycopy(currentGameMatrix[r - 1], 0, currentGameMatrix[r], 0, cols);
        }
        for (int c = 0; c < cols; c++) currentGameMatrix[0][c] = 0;
    }

    @Override
    public Score getScore() {
        return score;
    }

    @Override
    public void newGame() {
        currentGameMatrix = new int[rows + HIDDEN_ROWS][cols];
        score.reset();
        nextBrick = createRandomBrickRotator();
        spawnNextBrick();
    }

    @Override
    public boolean isCellEmpty(int row, int col) {
        int matrixRow = row + HIDDEN_ROWS;
        return matrixRow >= 0 && matrixRow < currentGameMatrix.length && col >= 0 && col < cols
                ? currentGameMatrix[matrixRow][col] == 0
                : false;
    }

    @Override
    public int getWidth() {
        return cols;
    }

    @Override
    public int getHeight() {
        return rows;
    }

    @Override
    public void addBrickToBoard(BrickRotator brick) {
        mergeBrickToBackground();
    }
}
