package com.comp2042.logic.bricks;

import javafx.scene.paint.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Concrete implementation of the S-shaped Tetris brick (tetromino).
 * The S-brick is a zigzag piece that mirrors the Z-brick, with 2 rotation states.
 * Standard color: Green.
 */
public class SBrick extends Brick {

    private final List<int[][]> brickMatrix = new ArrayList<>();

    /**
     * Constructs an S-brick at the specified starting position.
     * Initializes both rotation states of the S-shaped tetromino.
     * Uses value 5 in matrices to represent S-brick type.
     *
     * @param startX The starting X-coordinate on the game grid
     * @param startY The starting Y-coordinate on the game grid
     */
    public SBrick(int startX, int startY) {
        super(startX, startY, BrickType.S);

        // State 0: S-brick horizontal orientation
        brickMatrix.add(new int[][]{
                {0, 0, 0, 0},
                {0, 5, 5, 0},
                {5, 5, 0, 0},
                {0, 0, 0, 0}
        });

        // State 1: S-brick vertical orientation
        brickMatrix.add(new int[][]{
                {5, 0, 0, 0},
                {5, 5, 0, 0},
                {0, 5, 0, 0},
                {0, 0, 0, 0}
        });
    }

    /**
     * Gets a deep copy of all rotation matrices for the S-brick.
     * Each matrix represents one rotation state (0=empty, 5=filled for S-brick).
     *
     * @return List containing two 4x4 matrices representing both orientations
     */
    @Override
    public List<int[][]> getShapeMatrix() {
        List<int[][]> copy = new ArrayList<>();
        for (int[][] matrix : brickMatrix) {
            int[][] newMatrix = new int[matrix.length][matrix[0].length];
            for (int i = 0; i < matrix.length; i++) {
                System.arraycopy(matrix[i], 0, newMatrix[i], 0, matrix[i].length);
            }
            copy.add(newMatrix);
        }
        return copy;
    }

    /**
     * Gets the color of the S-brick.
     * Overrides the base method to ensure green color.
     *
     * @return Green color for the S-brick
     */
    @Override
    public Color getColor() {
        return Color.GREEN;
    }
}