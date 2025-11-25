package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.comp2042.logic.bricks.BrickRotator;
import com.comp2042.logic.bricks.BrickRotator.NextShapeInfo;

/**
 * SimpleBoard implementation for Tetris.
 * Handles piece generation, movement, rotation, collision,
 * row clearing, scoring, ghost piece logic, and power-ups.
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
    private Point currentOffset;   // x = col, y = row (can be negative on spawn)
    private final Score score;
    private final Random random;

    /* =========================
       Constructors
       ========================= */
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

        // O-Piece
        List<int[][]> oPiece = new ArrayList<>();
        oPiece.add(new int[][]{{1, 1}, {1, 1}});
        allShapes.add(oPiece);

        // I-Piece
        List<int[][]> iPiece = new ArrayList<>();
        iPiece.add(new int[][]{{0, 0, 0, 0}, {1, 1, 1, 1}, {0, 0, 0, 0}, {0, 0, 0, 0}});
        iPiece.add(new int[][]{{0, 0, 1, 0}, {0, 0, 1, 0}, {0, 0, 1, 0}, {0, 0, 1, 0}});
        allShapes.add(iPiece);

        // T-Piece
        List<int[][]> tPiece = new ArrayList<>();
        tPiece.add(new int[][]{{0, 1, 0}, {1, 1, 1}});
        tPiece.add(new int[][]{{1, 0}, {1, 1}, {1, 0}});
        tPiece.add(new int[][]{{1, 1, 1}, {0, 1, 0}});
        tPiece.add(new int[][]{{0, 1}, {1, 1}, {0, 1}});
        allShapes.add(tPiece);

        // S-Piece
        List<int[][]> sPiece = new ArrayList<>();
        sPiece.add(new int[][]{{0, 1, 1}, {1, 1, 0}});
        sPiece.add(new int[][]{{1, 0}, {1, 1}, {0, 1}});
        allShapes.add(sPiece);

        // Z-Piece
        List<int[][]> zPiece = new ArrayList<>();
        zPiece.add(new int[][]{{1, 1, 0}, {0, 1, 1}});
        zPiece.add(new int[][]{{0, 1}, {1, 1}, {1, 0}});
        allShapes.add(zPiece);

        // J-Piece
        List<int[][]> jPiece = new ArrayList<>();
        jPiece.add(new int[][]{{1, 0, 0}, {1, 1, 1}});
        jPiece.add(new int[][]{{1, 1}, {1, 0}, {1, 0}});
        jPiece.add(new int[][]{{1, 1, 1}, {0, 0, 1}});
        jPiece.add(new int[][]{{0, 1}, {0, 1}, {1, 1}});
        allShapes.add(jPiece);

        // L-Piece
        List<int[][]> lPiece = new ArrayList<>();
        lPiece.add(new int[][]{{0, 0, 1}, {1, 1, 1}});
        lPiece.add(new int[][]{{1, 0}, {1, 0}, {1, 1}});
        lPiece.add(new int[][]{{1, 1, 1}, {1, 0, 0}});
        lPiece.add(new int[][]{{1, 1}, {0, 1}, {0, 1}});
        allShapes.add(lPiece);

        int randomIndex = random.nextInt(allShapes.size());
        return new BrickRotator(allShapes.get(randomIndex));
    }

    /* =========================
       Collision Detection
       ========================= */
    private boolean isColliding(int x, int y, int[][] shape) {
        int boardRows = currentGameMatrix.length;
        int boardCols = currentGameMatrix[0].length;

        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[0].length; c++) {
                if (shape[r][c] == 0) continue;

                int boardRow = y + r;
                int boardCol = x + c;

                if (boardCol < 0 || boardCol >= boardCols) return true;
                if (boardRow >= boardRows) return true;
                if (boardRow >= 0 && currentGameMatrix[boardRow][boardCol] > 0) return true;
            }
        }
        return false;
    }

    /* =========================
       Brick Movement
       ========================= */
    @Override
    public boolean moveBrickDown() {
        if (currentOffset == null || currentBrick == null) return false;
        int nextY = currentOffset.y + 1;
        if (!isColliding(currentOffset.x, nextY, currentBrick.getCurrentShape())) {
            currentOffset.y = nextY;
            return true;
        }
        return false;
    }

    @Override
    public boolean moveBrickLeft() {
        if (currentOffset == null || currentBrick == null) return false;
        int nextX = currentOffset.x - 1;
        if (!isColliding(nextX, currentOffset.y, currentBrick.getCurrentShape())) {
            currentOffset.x = nextX;
            return true;
        }
        return false;
    }

    @Override
    public boolean moveBrickRight() {
        if (currentOffset == null || currentBrick == null) return false;
        int nextX = currentOffset.x + 1;
        if (!isColliding(nextX, currentOffset.y, currentBrick.getCurrentShape())) {
            currentOffset.x = nextX;
            return true;
        }
        return false;
    }

    @Override
    public boolean rotateLeftBrick() {
        if (currentOffset == null || currentBrick == null) return false;
        NextShapeInfo nextShapeInfo = currentBrick.getNextShapeInfo();
        if (nextShapeInfo == null) return false;

        int[][] rotated = nextShapeInfo.getShape();
        int x = currentOffset.x;
        int y = currentOffset.y;

        int[][] kicks = {{0,0}, {-1,0}, {1,0}, {-2,0}, {2,0}, {0,-1}};
        for (int[] k : kicks) {
            int newX = x + k[0];
            int newY = y + k[1];
            if (!isColliding(newX, newY, rotated)) {
                currentOffset.x = newX;
                currentOffset.y = newY;
                currentBrick.setCurrentShape(nextShapeInfo.getShapeIndex());
                return true;
            }
        }
        return false;
    }

    /* =========================
       Spawn / Next Brick
       ========================= */
    private boolean spawnNextBrick() {
        currentBrick = nextBrick;
        int[][] shape = currentBrick.getCurrentShape();

        // Clamp spawnX to ensure it fits in board
        int spawnX = Math.max(0, Math.min(cols - shape[0].length, cols / 2 - (shape[0].length / 2)));
        // Correct spawnY using getShapeHeight()
        int spawnY = HIDDEN_ROWS - currentBrick.getShapeHeight();
        currentOffset = new Point(spawnX, spawnY);

        // Horizontal nudge to avoid collisions
        int[][] nudges = {{0,0}, {-1,0}, {1,0}, {-2,0}, {2,0}};
        boolean canSpawn = false;
        for (int[] n : nudges) {
            int x = spawnX + n[0];
            int y = spawnY + n[1];
            if (!isColliding(x, y, shape)) {
                currentOffset.x = x;
                currentOffset.y = y;
                canSpawn = true;
                break;
            }
        }

        generateNextBrick();
        return canSpawn;
    }

    private void generateNextBrick() {
        nextBrick = createRandomBrickRotator();
    }

    @Override
    public boolean createNewBrick() {
        return spawnNextBrick();
    }

    /* =========================
       Ghost Piece
       ========================= */
    private int calculateGhostY() {
        if (currentBrick == null || currentOffset == null) return -1;
        int ghostY = currentOffset.y;
        while (!isColliding(currentOffset.x, ghostY + 1, currentBrick.getCurrentShape())) ghostY++;
        return ghostY;
    }

    /* =========================
       View Data
       ========================= */
    @Override
    public ViewData getViewData() {
        if (currentBrick == null || currentOffset == null) return null;
        int ghostY = calculateGhostY();
        return new ViewData(currentBrick.getCurrentShape(), currentOffset.x, currentOffset.y, ghostY);
    }

    @Override
    public ViewData getNextBrickViewData() {
        if (nextBrick == null) return null;
        return new ViewData(nextBrick.getCurrentShape(), 0, 0, 0);
    }

    @Override
    public int[][] getBoardMatrix() {
        return currentGameMatrix;
    }

    public BrickRotator getCurrentBrick() {
        return currentBrick;
    }

    /* =========================
       Merge & Clear Lines
       ========================= */
    @Override
    public void mergeBrickToBackground() {
        if (currentBrick == null || currentOffset == null) return;
        int[][] shape = currentBrick.getCurrentShape();
        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[0].length; c++) {
                if (shape[r][c] == 0) continue;
                int boardRow = currentOffset.y + r;
                int boardCol = currentOffset.x + c;
                if (boardRow >= 0 && boardRow < currentGameMatrix.length &&
                        boardCol >= 0 && boardCol < cols) {
                    currentGameMatrix[boardRow][boardCol] = 1;
                }
            }
        }
        applyPowerUpEffect();
    }

    @Override
    public ClearRow clearRows() {
        int cleared = 0;
        for (int r = currentGameMatrix.length - 1; r >= 0; r--) {
            if (isRowFull(r)) { removeRow(r); cleared++; r++; }
        }
        if (cleared > 0) score.add(cleared * 100);
        return new ClearRow(cleared, currentGameMatrix, cols);
    }

    private boolean isRowFull(int row) {
        for (int c = 0; c < cols; c++) if (currentGameMatrix[row][c] == 0) return false;
        return true;
    }

    private void removeRow(int row) {
        for (int r = row; r > 0; r--) System.arraycopy(currentGameMatrix[r - 1], 0, currentGameMatrix[r], 0, cols);
        for (int c = 0; c < cols; c++) currentGameMatrix[0][c] = 0;
    }

    @Override
    public Score getScore() { return score; }

    @Override
    public void newGame() {
        currentGameMatrix = new int[rows + HIDDEN_ROWS][cols];
        score.reset();
        this.nextBrick = createRandomBrickRotator();
        spawnNextBrick();
    }

    /* =========================
       Power-Up System
       ========================= */
    private void applyPowerUpEffect() {
        if (currentBrick == null || !currentBrick.hasBrick() || !currentBrick.isPowerUp()) return;
        score.add(50);
    }
}
