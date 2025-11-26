package com.comp2042.logic.bricks;

import javafx.scene.paint.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents the "O" Tetris brick (yellow).
 */
public class OBrick extends Brick {

    private final List<int[][]> brickMatrix = new ArrayList<>();

    public OBrick(int startX, int startY) {
        super(startX, startY, BrickType.O);

        // O brick has only one rotation (square)
        brickMatrix.add(new int[][]{
                {0, 0, 0, 0},
                {0, 4, 4, 0},
                {0, 4, 4, 0},
                {0, 0, 0, 0}
        });
    }

    @Override
    public List<int[][]> getShapeMatrix() {
        // Return a deep copy to prevent external modification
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

    @Override
    public Color getColor() {
        return Color.YELLOW;
    }
}
