package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.comp2042.logic.bricks.BrickRotator;
import com.comp2042.logic.bricks.BrickRotator.NextShapeInfo;
import javafx.scene.paint.Color; // Kept but getColorForType is removed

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
        jPiece.add(new int[][]{{6, 6, 6}, {0, 0, 6}});
        jPiece.add(new int[][]{{0, 6}, {0, 6}, {6, 6}});
        allShapes.add(jPiece);

        // L
        List<int[][]> lPiece = new ArrayList<>();
        lPiece.add(new int[][]{{0, 0, 7}, {7, 7, 7}});
        lPiece.add(new int[][]{{7, 0}, {7, 0}, {7, 7}});
        lPiece.add(new int[][]{{7, 7, 7}, {7, 0, 0}});
        lPiece.add(new int[][]{{7, 7}, {0, 7}, {0, 7}});
        allShapes.add(lPiece);

        int randomIndex = random.nextInt(allShapes.size());
        int typeId = randomIndex + 1; // 1–7
        return new BrickRotator(allShapes.get(randomIndex), typeId);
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
       GameController-friendly canMove
       ========================= */
    @Override // FIX: Now correctly implements the Board interface method.
    public boolean canMove(BrickRotator brick, int dx, int dy) {
        // The implementation still uses currentOffset to preserve the original logic flow.
        if (currentBrick == null || currentOffset == null) return false;
        int newX = currentOffset.x + dx;
        int newY = currentOffset.y + dy;
        // The `brick` parameter is technically ignored, as the original logic only checks
        // the current brick, but the signature now matches the interface.
        return !isColliding(newX, newY, currentBrick.getCurrentShape());
    }

    /* =========================
       Movement
       ========================= */
    @Override
    public boolean moveBrickDown() {
        if (currentBrick == null || currentOffset == null) return false;
        int newY = currentOffset.y + 1;
        if (!isColliding(currentOffset.x, newY, currentBrick.getCurrentShape())) {
            currentOffset.y = newY;
            return true;
        }
        return false;
    }

    @Override
    public boolean moveBrickLeft() {
        if (currentBrick == null || currentOffset == null) return false;
        int newX = currentOffset.x - 1;
        if (!isColliding(newX, currentOffset.y, currentBrick.getCurrentShape())) {
            currentOffset.x = newX;
            return true;
        }
        return false;
    }

    @Override
    public boolean moveBrickRight() {
        if (currentBrick == null || currentOffset == null) return false;
        int newX = currentOffset.x + 1;
        if (!isColliding(newX, currentOffset.y, currentBrick.getCurrentShape())) {
            currentOffset.x = newX;
            return true;
        }
        return false;
    }

    @Override
    public boolean rotateLeftBrick() {
        if (currentBrick == null || currentOffset == null) return false;
        NextShapeInfo nextInfo = currentBrick.getNextShapeInfo();
        if (nextInfo == null) return false;

        int[][] rotated = nextInfo.getShape();
        int[][] kicks = {{0,0},{-1,0},{1,0},{-2,0},{2,0},{0,-1}};
        int x = currentOffset.x;
        int y = currentOffset.y;

        for (int[] k : kicks) {
            int nx = x + k[0];
            int ny = y + k[1];
            if (!isColliding(nx, ny, rotated)) {
                currentOffset.x = nx;
                currentOffset.y = ny;
                currentBrick.setCurrentShape(nextInfo.getShapeIndex());
                return true;
            }
        }
        return false;
    }

    /* =========================
       Spawn / Next Brick Logic
       ========================= */
    private boolean spawnNextBrick() {
        currentBrick = nextBrick;
        int[][] shape = currentBrick.getCurrentShape();

        int spawnX = Math.max(0, Math.min(cols - shape[0].length, cols / 2 - shape[0].length / 2));
        int spawnY = HIDDEN_ROWS - currentBrick.getShapeHeight();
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

    @Override
    public boolean createNewBrick() {
        return spawnNextBrick();
    }

    /* =========================
       Ghost Piece Logic
       ========================= */
    private int calculateGhostY() {
        int gy = currentOffset.y;
        while (!isColliding(currentOffset.x, gy + 1, currentBrick.getCurrentShape())) gy++;
        return gy;
    }

    /* =========================
       ViewData
       ========================= */
    @Override
    public ViewData getViewData() {
        if (currentBrick == null || currentOffset == null) return null;
        int ghostY = calculateGhostY();
        return new ViewData(
                currentBrick.getCurrentShape(),
                currentOffset.x,
                currentOffset.y,
                ghostY,
                currentBrick.getBrickType(),
                false
        );
    }

    @Override
    public ViewData getNextBrickViewData() {
        if (nextBrick == null) return null;
        return new ViewData(
                nextBrick.getCurrentShape(),
                0,0,0,
                nextBrick.getBrickType(),
                false
        );
    }

    @Override
    public int[][] getBoardMatrix() {
        return currentGameMatrix;
    }

    public BrickRotator getCurrentBrick() {
        return currentBrick;
    }

    /* =========================
       Lock / Merge
       ========================= */
    public void lockPiece() {
        if (currentBrick == null || currentOffset == null) return;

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

        applyPowerUpEffect();
    }

    @Override
    public void mergeBrickToBackground() {
        lockPiece();
    }

    /* =========================
       Color Mapping (REMOVED: Was marked as unused)
       ========================= */
    // private Color getColorForType(int type) {
    //     return switch (type) {
    //         case 1 -> Color.YELLOW;
    //         case 2 -> Color.CYAN;
    //         case 3 -> Color.PURPLE;
    //         case 4 -> Color.LIMEGREEN;
    //         case 5 -> Color.RED;
    //         case 6 -> Color.BLUE;
    //         case 7 -> Color.ORANGE;
    //         default -> Color.GRAY;
    //     };
    // }

    /* =========================
       Clear Rows
       ========================= */
    @Override
    public ClearRow clearRows() {
        int cleared = 0;
        for (int r = currentGameMatrix.length - 1; r >= 0; r--) {
            if (isRowFull(r)) {
                removeRow(r);
                cleared++;
                r++; // recheck shifted row
            }
        }
        if (cleared > 0) score.add(cleared * 100);
        return new ClearRow(cleared, currentGameMatrix, cols);
    }

    private boolean isRowFull(int row) {
        for (int c = 0; c < cols; c++)
            if (currentGameMatrix[row][c] == 0) return false;
        return true;
    }

    private void removeRow(int row) {
        for (int r = row; r > 0; r--)
            System.arraycopy(currentGameMatrix[r - 1], 0, currentGameMatrix[r], 0, cols);
        for (int c = 0; c < cols; c++)
            currentGameMatrix[0][c] = 0;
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

    /* =========================
       Power-Up Effect
       ========================= */
    private void applyPowerUpEffect() {
        if (currentBrick != null && currentBrick.isPowerUp()) {
            score.add(50);
        }
    }
}