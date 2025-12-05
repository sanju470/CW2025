package com.comp2042.logic.bricks;

import javafx.scene.paint.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Concrete implementation of the O-shaped Tetris brick (tetromino).
 * The O-brick is a 2x2 square piece that has only one rotation state.
 * Standard color: Yellow.
 */
public class OBrick extends Brick {

    private final List<int[][]> brickMatrix = new ArrayList<>();

    /**
     * Constructs an O-brick at the specified starting position.
     * The O-brick has only one rotation state since it's symmetrical.
     * Uses value 4 in matrices to represent O-brick type.
     *
     * @param startX The starting X-coordinate on the game grid
     * @param startY The starting Y-coordinate on the game grid
     */
    public OBrick(int startX, int startY) {
        super(startX, startY, BrickType.O);

        // O-brick has only one orientation (2x2 square)
        brickMatrix.add(new int[][]{
                {0, 0, 0, 0},
                {0, 4, 4, 0},
                {0, 4, 4, 0},
                {0, 0, 0, 0}
        });
    }

    /**
     * Gets a deep copy of the rotation matrix for the O-brick.
     * Since O-brick doesn't rotate, returns a list with one matrix.
     *
     * @return List containing a single 4x4 matrix representing the square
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
     * Gets the color of the O-brick.
     * Overrides the base method to ensure yellow color.
     *
     * @return Yellow color for the O-brick
     */
    @Override
    public Color getColor() {
        return Color.YELLOW;
    }
}