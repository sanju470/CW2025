package com.comp2042.logic.bricks;

import javafx.scene.paint.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Concrete implementation of the J-shaped Tetris brick (tetromino).
 * The J-brick is an L-shaped piece that mirrors the L-brick, with 4 rotation states.
 * Standard color: Blue.
 */
public class JBrick extends Brick {

    private final List<int[][]> brickMatrix = new ArrayList<>();

    /**
     * Constructs a J-brick at the specified starting position.
     * Initializes all four rotation states of the J-shaped tetromino.
     * Uses value 2 in matrices to represent J-brick type.
     *
     * @param startX The starting X-coordinate on the game grid
     * @param startY The starting Y-coordinate on the game grid
     */
    public JBrick(int startX, int startY) {
        super(startX, startY, BrickType.J);

        // State 0: J pointing right (┐ shape)
        brickMatrix.add(new int[][]{
                {0, 0, 0, 0},
                {2, 2, 2, 0},
                {0, 0, 2, 0},
                {0, 0, 0, 0}
        });

        // State 1: J pointing up (┘ shape)
        brickMatrix.add(new int[][]{
                {0, 0, 0, 0},
                {0, 2, 2, 0},
                {0, 2, 0, 0},
                {0, 2, 0, 0}
        });

        // State 2: J pointing left (└ shape)
        brickMatrix.add(new int[][]{
                {0, 0, 0, 0},
                {0, 2, 0, 0},
                {0, 2, 2, 2},
                {0, 0, 0, 0}
        });

        // State 3: J pointing down (┌ shape)
        brickMatrix.add(new int[][]{
                {0, 0, 2, 0},
                {0, 0, 2, 0},
                {0, 2, 2, 0},
                {0, 0, 0, 0}
        });
    }

    /**
     * Gets a deep copy of all rotation matrices for the J-brick.
     * Each matrix represents one rotation state (0=empty, 2=filled for J-brick).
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
     * Gets the color of the J-brick.
     * Overrides the base method to ensure blue color.
     *
     * @return Blue color for the J-brick
     */
    @Override
    public Color getColor() {
        return Color.BLUE;
    }
}