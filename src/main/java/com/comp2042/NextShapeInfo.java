package com.comp2042;

import com.comp2042.logic.bricks.Brick;

public final class NextShapeInfo {

    private final int[][] shape;
    private final int position;

    // Added field to track power-up status
    private final boolean isPowerUp;

    // Optional: store a simple type name instead of BrickType
    private final String brickTypeName;

    public NextShapeInfo(final int[][] shape, final int position,
                         final boolean isPowerUp, final String brickTypeName) {
        this.shape = shape;
        this.position = position;
        this.isPowerUp = isPowerUp;
        this.brickTypeName = brickTypeName;
    }

    public int[][] getShape() {
        return MatrixOperations.copy(shape);
    }

    public int getPosition() {
        return position;
    }

    public boolean isPowerUp() {
        return isPowerUp;
    }

    public String getBrickTypeName() {
        return brickTypeName;
    }
}
