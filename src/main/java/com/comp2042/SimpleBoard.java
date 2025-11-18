package com.comp2042;

import java.awt.*;
import com.comp2042.logic.bricks.BrickRotator; // ✅ Ensure this import exists

/**
 * SimpleBoard implementation for Tetris game.
 * Handles brick movement, rotation, merging, and line clearing.
 */
public class SimpleBoard implements Board {

    private final int width;
    private final int height;
    private final BrickRotator brickRotator;
    private int[][] currentGameMatrix;
    private Point currentOffset;
    private final Score score;

    public SimpleBoard(int width, int height) {
        this.width = width;
        this.height = height;
        this.currentGameMatrix = new int[width][height];
        this.brickRotator = new BrickRotator();

        // ✅ Add a default shape to prevent ArrayIndexOutOfBoundsException
        int[][] defaultShape = {
                {1, 1},
                {1, 1}
        };
        brickRotator.addShape(defaultShape);

        this.score = new Score();
        createNewBrick(); // spawn first brick
    }

    @Override
    public boolean moveBrickDown() {
        Point p = new Point(currentOffset);
        p.translate(0, 1);

        if (MatrixOperations.intersect(currentGameMatrix, brickRotator.getCurrentShape(), p.x, p.y)) {
            return false;
        } else {
            currentOffset = p;
            return true;
        }
    }

    @Override
    public boolean moveBrickLeft() {
        Point p = new Point(currentOffset);
        p.translate(-1, 0);

        if (MatrixOperations.intersect(currentGameMatrix, brickRotator.getCurrentShape(), p.x, p.y)) {
            return false;
        } else {
            currentOffset = p;
            return true;
        }
    }

    @Override
    public boolean moveBrickRight() {
        Point p = new Point(currentOffset);
        p.translate(1, 0);

        if (MatrixOperations.intersect(currentGameMatrix, brickRotator.getCurrentShape(), p.x, p.y)) {
            return false;
        } else {
            currentOffset = p;
            return true;
        }
    }

    @Override
    public boolean rotateLeftBrick() {
        BrickRotator.NextShapeInfo nextShape = brickRotator.getNextShape();

        if (MatrixOperations.intersect(currentGameMatrix, nextShape.getShape(), currentOffset.x, currentOffset.y)) {
            return false;
        } else {
            brickRotator.setCurrentShape(nextShape.getShapeIndex());
            return true;
        }
    }

    @Override
    public boolean createNewBrick() {
        // Reset brick (can be replaced with a random shape generator)
        brickRotator.setCurrentShape(0); // ensure we have a valid shape
        currentOffset = new Point(width / 2 - 1, 0);

        return MatrixOperations.intersect(currentGameMatrix, brickRotator.getCurrentShape(), currentOffset.x, currentOffset.y);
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
                null // no next brick
        );
    }

    private void applyPowerUpEffect() {
        if (!brickRotator.hasBrick() || !brickRotator.isPowerUp()) return;

        score.add(50); // example bonus
        // TODO: Add more effects like clearing a line, slowing down, etc.
    }

    @Override
    public void mergeBrickToBackground() {
        currentGameMatrix = MatrixOperations.merge(currentGameMatrix, brickRotator.getCurrentShape(), currentOffset.x, currentOffset.y);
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
        currentGameMatrix = new int[width][height];
        score.reset();
        createNewBrick();
    }

    /** Returns the current brick (BrickRotator) */
    public BrickRotator getCurrentBrick() {
        return brickRotator;
    }
}
