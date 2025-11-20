package com.comp2042;

import java.awt.*;
import com.comp2042.logic.bricks.BrickRotator;

/**
 * SimpleBoard implementation for Tetris game.
 */
public class SimpleBoard implements Board {

    public static final int DEFAULT_ROWS = 20; // standard Tetris height
    public static final int DEFAULT_COLS = 10; // standard Tetris width

    private final int rows;
    private final int cols;
    private final BrickRotator brickRotator;
    private int[][] currentGameMatrix;
    private Point currentOffset;
    private final Score score;

    /** Default constructor: 20x10 */
    public SimpleBoard() {
        this.rows = DEFAULT_ROWS;
        this.cols = DEFAULT_COLS;
        this.currentGameMatrix = new int[rows][cols];
        this.brickRotator = new BrickRotator();

        // Add a default shape to prevent errors
        int[][] defaultShape = {
                {1, 1},
                {1, 1}
        };
        brickRotator.addShape(defaultShape);

        this.score = new Score();
        createNewBrick();
    }

    /** Optional: Constructor to specify custom rows/cols */
    public SimpleBoard(int rows, int cols) {
        this.rows = rows;
        this.cols = cols;
        this.currentGameMatrix = new int[rows][cols];
        this.brickRotator = new BrickRotator();

        int[][] defaultShape = {
                {1, 1},
                {1, 1}
        };
        brickRotator.addShape(defaultShape);

        this.score = new Score();
        createNewBrick();
    }

    @Override
    public boolean moveBrickDown() {
        Point p = new Point(currentOffset);
        p.translate(0, 1);

        if (!canPlace(brickRotator.getCurrentShape(), p.x, p.y)) return false;
        currentOffset = p;
        return true;
    }

    @Override
    public boolean moveBrickLeft() {
        Point p = new Point(currentOffset);
        p.translate(-1, 0);

        if (!canPlace(brickRotator.getCurrentShape(), p.x, p.y)) return false;
        currentOffset = p;
        return true;
    }

    @Override
    public boolean moveBrickRight() {
        Point p = new Point(currentOffset);
        p.translate(1, 0);

        if (!canPlace(brickRotator.getCurrentShape(), p.x, p.y)) return false;
        currentOffset = p;
        return true;
    }

    @Override
    public boolean rotateLeftBrick() {
        BrickRotator.NextShapeInfo nextShape = brickRotator.getNextShape();
        if (!canPlace(nextShape.getShape(), currentOffset.x, currentOffset.y)) return false;

        brickRotator.setCurrentShape(nextShape.getShapeIndex());
        return true;
    }

    @Override
    public boolean createNewBrick() {
        brickRotator.setCurrentShape(0); // default or random
        currentOffset = new Point(cols / 2 - 1, 0);

        // Collision → game over
        return !canPlace(brickRotator.getCurrentShape(), currentOffset.x, currentOffset.y);
    }

    @Override
    public int[][] getBoardMatrix() {
        return currentGameMatrix;
    }

    @Override
    public ViewData getViewData() {
        return new ViewData(
                brickRotator.getCurrentShape(),
                currentOffset.x,
                currentOffset.y,
                null
        );
    }

    @Override
    public void mergeBrickToBackground() {
        currentGameMatrix = MatrixOperations.merge(currentGameMatrix, brickRotator.getCurrentShape(),
                currentOffset.x, currentOffset.y);
        applyPowerUpEffect();
    }

    @Override
    public ClearRow clearRows() {
        ClearRow clearRow = MatrixOperations.checkRemoving(currentGameMatrix);
        currentGameMatrix = clearRow.getNewMatrix();
        return clearRow;
    }

    @Override
    public Score getScore() {
        return score;
    }

    @Override
    public void newGame() {
        currentGameMatrix = new int[rows][cols];
        score.reset();
        createNewBrick();
    }

    public BrickRotator getCurrentBrick() {
        return brickRotator;
    }

    private boolean canPlace(int[][] shape, int x, int y) {
        return !MatrixOperations.intersect(currentGameMatrix, shape, x, y);
    }

    private void applyPowerUpEffect() {
        if (!brickRotator.hasBrick() || !brickRotator.isPowerUp()) return;
        score.add(50);
    }
}
