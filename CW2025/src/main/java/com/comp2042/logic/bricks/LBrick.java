package com.comp2042.logic.bricks;

import javafx.scene.paint.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Concrete implementation of the L-shaped Tetris brick (tetromino).
 * The L-brick is an L-shaped piece that mirrors the J-brick, with 4 rotation states.
 * Standard color: Orange.
 */
public class LBrick extends Brick {

    private final List<int[][]> brickMatrix = new ArrayList<>();

    /**
     * Constructs an L-brick at the specified starting position.
     * Initializes all four rotation states of the L-shaped tetromino.
     * Uses value 3 in matrices to represent L-brick type.
     *
     * @param startX The starting X-coordinate on the game grid
     * @param startY The starting Y-coordinate on the game grid
     */
    public LBrick(int startX, int startY) {
        super(startX, startY, BrickType.L);

        // State 0: L pointing left (┌ shape)
        brickMatrix.add(new int[][]{
                {0, 0, 0, 0},
                {0, 3, 3, 3},
                {0, 3, 0, 0},
                {0, 0, 0, 0}
        });

        // State 1: L pointing up (┐ shape)
        brickMatrix.add(new int[][]{
                {0, 0, 0, 0},
                {0, 3, 3, 0},
                {0, 0, 3, 0},
                {0, 0, 3, 0}
        });

        // State 2: L pointing right (┘ shape)
        brickMatrix.add(new int[][]{
                {0, 0, 0, 0},
                {0, 0, 3, 0},
                {3, 3, 3, 0},
                {0, 0, 0, 0}
        });

        // State 3: L pointing down (└ shape)
        brickMatrix.add(new int[][]{
                {0, 3, 0, 0},
                {0, 3, 0, 0},
                {0, 3, 3, 0},
                {0, 0, 0, 0}
        });
    }

    /**
     * Gets a deep copy of all rotation matrices for the L-brick.
     * Each matrix represents one rotation state (0=empty, 3=filled for L-brick).
     *
     * @return List containing four 4x4 matrices representing all orientations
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
     * Gets the color of the L-brick.
     * Overrides the base method to ensure orange color.
     *
     * @return Orange color for the L-brick
     */
    @Override
    public Color getColor() {
        return Color.ORANGE;
    }
}