package com.comp2042.logic.bricks;

import javafx.scene.paint.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Concrete implementation of the Z-shaped Tetris brick (tetromino).
 * The Z-brick is a zigzag piece that mirrors the S-brick, with 2 rotation states.
 * Standard color: Red.
 */
public class ZBrick extends Brick {

    private final List<int[][]> brickMatrix = new ArrayList<>();

    /**
     * Constructs a Z-brick at the specified starting position.
     * Initializes both rotation states of the Z-shaped tetromino.
     * Uses value 7 in matrices to represent Z-brick type.
     *
     * @param startX The starting X-coordinate on the game grid
     * @param startY The starting Y-coordinate on the game grid
     */
    public ZBrick(int startX, int startY) {
        super(startX, startY, BrickType.Z);

        // State 0: Z-brick horizontal orientation
        brickMatrix.add(new int[][]{
                {0, 0, 0, 0},
                {7, 7, 0, 0},
                {0, 7, 7, 0},
                {0, 0, 0, 0}
        });

        // State 1: Z-brick vertical orientation
        brickMatrix.add(new int[][]{
                {0, 7, 0, 0},
                {7, 7, 0, 0},
                {7, 0, 0, 0},
                {0, 0, 0, 0}
        });
    }

    /**
     * Gets a deep copy of all rotation matrices for the Z-brick.
     * Each matrix represents one rotation state (0=empty, 7=filled for Z-brick).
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
     * Gets the color of the Z-brick.
     * Overrides the base method to ensure red color.
     *
     * @return Red color for the Z-brick
     */
    @Override
    public Color getColor() {
        return Color.RED;
    }
}