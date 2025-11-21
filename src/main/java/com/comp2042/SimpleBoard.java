package com.comp2042;

import java.awt.Point;
import java.util.Random;
import com.comp2042.logic.bricks.BrickRotator;

/**
 * SimpleBoard implementation for Tetris.
 * Handles movement, rotation, collision detection, row clearing,
 * scoring, next brick preview, ghost piece logic, and power-up hooks.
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

        this.currentBrick = new BrickRotator();
        this.nextBrick = new BrickRotator();

        addAllShapes(currentBrick);
        addAllShapes(nextBrick);

        generateNextBrick();
        spawnNextBrick();
    }

    /* Add all Tetris shapes to BrickRotator */
    private void addAllShapes(BrickRotator rotator) {
        rotator.addShape(new int[][]{{1, 1}, {1, 1}});                   // O
        rotator.addShape(new int[][]{{1, 1, 1, 1}});                     // I
        rotator.addShape(new int[][]{{0, 1, 0}, {1, 1, 1}});             // T
        rotator.addShape(new int[][]{{0, 1, 1}, {1, 1, 0}});             // S
        rotator.addShape(new int[][]{{1, 1, 0}, {0, 1, 1}});             // Z
        rotator.addShape(new int[][]{{1, 0, 0}, {1, 1, 1}});             // J
        rotator.addShape(new int[][]{{0, 0, 1}, {1, 1, 1}});             // L
    }

    /* =========================
       Collision helper
       ========================= */
    private boolean isColliding(int x, int y, int[][] shape) {
        int boardRows = currentGameMatrix.length;
        int boardCols = currentGameMatrix[0].length;

        for (int r = 0; r < shape.length; r++) {
            for (int c = 0; c < shape[0].length; c++) {

                if (shape[r][c] == 0) continue;

                int boardRow = y + r;
                int boardCol = x + c;

                // Out of bounds (left/right)
                if (boardCol < 0 || boardCol >= boardCols) return true;

                // Below bottom
                if (boardRow >= boardRows) return true;

                // Collision with existing block
                if (boardRow >= 0 && currentGameMatrix[boardRow][boardCol] > 0) return true;
            }
        }
        return false;
    }

    /* =========================
       Brick movement API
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

        BrickRotator.NextShapeInfo nextShape = currentBrick.getNextShape();
        int[][] rotated = nextShape.getShape();

        if (!isColliding(currentOffset.x, currentOffset.y, rotated)) {
            currentBrick.setCurrentShape(nextShape.getShapeIndex());
            return true;
        }
        return false;
    }

    /* =========================
       Next Brick / Spawn logic
       ========================= */
    private boolean spawnNextBrick() {
        currentBrick.setCurrentShape(nextBrick.getCurrentShapeIndex());

        int[][] shape = currentBrick.getCurrentShape();

        int spawnX = cols / 2 - (shape[0].length / 2);
        int spawnY = -getTopEmptyRows(shape);

        currentOffset = new Point(spawnX, spawnY);

        generateNextBrick();

        return !isColliding(currentOffset.x, currentOffset.y, shape);
    }

    private void generateNextBrick() {
        nextBrick.setCurrentShape(random.nextInt(nextBrick.getShapesCount()));
    }

    @Override
    public boolean createNewBrick() {
        return spawnNextBrick();
    }

    /* Count top empty rows (for spawn offset) */
    private int getTopEmptyRows(int[][] shape) {
        int empty = 0;
        for (int r = 0; r < shape.length; r++) {
            boolean hasBlock = false;
            for (int c = 0; c < shape[0].length; c++) {
                if (shape[r][c] != 0) { hasBlock = true; break; }
            }
            if (hasBlock) break;
            empty++;
        }
        return empty;
    }

    /* =========================
       Ghost Piece
       ========================= */
    private int calculateGhostY() {
        if (currentBrick == null || currentOffset == null) return -1;

        int ghostY = currentOffset.y;
        while (!isColliding(currentOffset.x, ghostY + 1, currentBrick.getCurrentShape())) {
            ghostY++;
        }
        return ghostY;
    }

    /* =========================
       ViewData for GUI
       ========================= */
    @Override
    public ViewData getViewData() {
        if (currentBrick == null || currentOffset == null) return null;

        int ghostY = calculateGhostY();

        return new ViewData(
                currentBrick.getCurrentShape(),
                currentOffset.x,
                currentOffset.y,
                ghostY
        );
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
                    currentGameMatrix[boardRow][boardCol] = shape[r][c];
                }
            }
        }

        applyPowerUpEffect();
    }

    @Override
    public ClearRow clearRows() {
        int cleared = 0;

        for (int r = currentGameMatrix.length - 1; r >= 0; r--) {
            if (isRowFull(r)) {
                removeRow(r);
                cleared++;
                r++; // recheck same row index
            }
        }

        if (cleared > 0) score.add(cleared * 100);

        return new ClearRow(cleared, currentGameMatrix, cols);
    }

    private boolean isRowFull(int row) {
        for (int c = 0; c < cols; c++) {
            if (currentGameMatrix[row][c] == 0) return false;
        }
        return true;
    }

    private void removeRow(int row) {
        for (int r = row; r > 0; r--) {
            System.arraycopy(currentGameMatrix[r - 1], 0, currentGameMatrix[r], 0, cols);
        }
        for (int c = 0; c < cols; c++) {
            currentGameMatrix[0][c] = 0;
        }
    }

    @Override
    public Score getScore() {
        return score;
    }

    @Override
    public void newGame() {
        currentGameMatrix = new int[rows + HIDDEN_ROWS][cols];
        score.reset();
        generateNextBrick();
        spawnNextBrick();
    }

    /* =========================
       Power-Up System
       ========================= */
    private void applyPowerUpEffect() {
        if (currentBrick == null) return;
        if (!currentBrick.hasBrick()) return;
        if (!currentBrick.isPowerUp()) return;

        score.add(50); // Example bonus
    }
}
