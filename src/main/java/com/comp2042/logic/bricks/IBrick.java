package com.comp2042.logic.bricks;

import javafx.scene.paint.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Concrete implementation of the I-shaped Tetris brick (tetromino).
 * The I-brick is a 4x1 line piece with 2 rotation states.
 * Standard color: Cyan.
 */
public class IBrick extends Brick {

    private final List<int[][]> brickMatrix = new ArrayList<>();

    /**
     * Constructs an I-brick at the specified starting position.
     * Initializes both rotation states of the I-shaped tetromino.
     *
     * @param startX The starting X-coordinate on the game grid
     * @param startY The starting Y-coordinate on the game grid
     */
    public IBrick(int startX, int startY) {
        super(startX, startY, BrickType.I);

        // Horizontal orientation (lying flat)
        brickMatrix.add(new int[][]{
                {0, 0, 0, 0},
                {1, 1, 1, 1},
                {0, 0, 0, 0},
                {0, 0, 0, 0}
        });

        // Vertical orientation (standing upright)
        brickMatrix.add(new int[][]{
                {0, 1, 0, 0},
                {0, 1, 0, 0},
                {0, 1, 0, 0},
                {0, 1, 0, 0}
        });
    }

    /**
     * Gets a deep copy of all rotation matrices for the I-brick.
     * Each matrix represents one rotation state (0=empty, 1=filled).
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
     * Gets the color of the I-brick.
     * Overrides the base method to ensure cyan color.
     *
     * @return Cyan color for the I-brick
     */
    @Override
    public Color getColor() {
        return Color.CYAN;
    }
}