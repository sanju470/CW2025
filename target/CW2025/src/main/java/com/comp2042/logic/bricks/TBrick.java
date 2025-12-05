package com.comp2042.logic.bricks;

import javafx.scene.paint.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Concrete implementation of the T-shaped Tetris brick (tetromino).
 * The T-brick is a T-shaped piece that has 4 rotation states and is symmetrical along one axis.
 * Standard color: Purple.
 */
public class TBrick extends Brick {

    private final List<int[][]> brickMatrix = new ArrayList<>();

    /**
     * Constructs a T-brick at the specified starting position.
     * Initializes all four rotation states of the T-shaped tetromino.
     * Uses value 6 in matrices to represent T-brick type.
     *
     * @param startX The starting X-coordinate on the game grid
     * @param startY The starting Y-coordinate on the game grid
     */
    public TBrick(int startX, int startY) {
        super(startX, startY, BrickType.T);

        // State 0: T pointing down (⊥ shape)
        brickMatrix.add(new int[][]{
                {0, 0, 0, 0},
                {6, 6, 6, 0},
                {0, 6, 0, 0},
                {0, 0, 0, 0}
        });

        // State 1: T pointing right (⊢ shape)
        brickMatrix.add(new int[][]{
                {0, 6, 0, 0},
                {0, 6, 6, 0},
                {0, 6, 0, 0},
                {0, 0, 0, 0}
        });

        // State 2: T pointing up (T shape)
        brickMatrix.add(new int[][]{
                {0, 6, 0, 0},
                {6, 6, 6, 0},
                {0, 0, 0, 0},
                {0, 0, 0, 0}
        });

        // State 3: T pointing left (⊣ shape)
        brickMatrix.add(new int[][]{
                {0, 6, 0, 0},
                {6, 6, 0, 0},
                {0, 6, 0, 0},
                {0, 0, 0, 0}
        });
    }

    /**
     * Gets a deep copy of all rotation matrices for the T-brick.
     * Each matrix represents one rotation state (0=empty, 6=filled for T-brick).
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
     * Gets the color of the T-brick.
     * Overrides the base method to ensure purple color.
     *
     * @return Purple color for the T-brick
     */
    @Override
    public Color getColor() {
        return Color.PURPLE;
    }
}