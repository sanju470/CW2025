package com.comp2042;

import javafx.scene.paint.Color;

public final class NextShapeInfo {
    // PREVIEW constants moved from GuiController
    public static final int PREVIEW_SIZE = 4;
    public static final double PREVIEW_CELL_SIZE = 20;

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
        // Return a copy to prevent external modification
        if (shape == null) return new int[0][0];
        int[][] copy = new int[shape.length][];
        for (int i = 0; i < shape.length; i++) {
            copy[i] = shape[i].clone();
        }
        return copy;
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

    /**
     * Utility method to get the preview shape centered in the preview panel
     */
    public int[][] getCenteredPreviewShape() {
        int[][] originalShape = getShape();
        int rows = originalShape.length;
        int cols = originalShape[0].length;

        // Create a centered preview shape within PREVIEW_SIZE bounds
        int[][] centered = new int[PREVIEW_SIZE][PREVIEW_SIZE];

        // Calculate centering offsets
        int rowOffset = (PREVIEW_SIZE - rows) / 2;
        int colOffset = (PREVIEW_SIZE - cols) / 2;

        // Copy the shape to the center
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (rowOffset + r < PREVIEW_SIZE && colOffset + c < PREVIEW_SIZE) {
                    centered[rowOffset + r][colOffset + c] = originalShape[r][c];
                }
            }
        }

        return centered;
    }

    /**
     * Check if the shape fits within the preview bounds
     */
    public boolean fitsInPreview() {
        int[][] shape = getShape();
        return shape.length <= PREVIEW_SIZE && shape[0].length <= PREVIEW_SIZE;
    }

    /**
     * Get preview dimensions for rendering
     */
    public PreviewDimensions getPreviewDimensions() {
        int[][] shape = getShape();
        return new PreviewDimensions(shape.length, shape[0].length);
    }

    /**
     * Inner class to represent preview dimensions
     */
    public static class PreviewDimensions {
        private final int rows;
        private final int cols;

        public PreviewDimensions(int rows, int cols) {
            this.rows = rows;
            this.cols = cols;
        }

        public int getRows() { return rows; }
        public int getCols() { return cols; }

        public boolean needsScaling() {
            return rows > PREVIEW_SIZE || cols > PREVIEW_SIZE;
        }

        public double getScaleFactor() {
            double rowScale = (double) PREVIEW_SIZE / rows;
            double colScale = (double) PREVIEW_SIZE / cols;
            return Math.min(rowScale, colScale);
        }
    }

    /**
     * Static factory method for creating a NextShapeInfo from ViewData
     * FIXED: Using correct ViewData methods
     */
    public static NextShapeInfo fromViewData(ViewData viewData) {
        if (viewData == null) {
            return new NextShapeInfo(new int[0][0], 0, false, "Unknown");
        }

        // Use the correct methods from ViewData - getBrickType() instead of getTypeId()
        int[][] shape = viewData.getShape();
        int brickType = viewData.getBrickType();
        String typeName = getTypeName(brickType);

        // ViewData doesn't have isPowerUp() method, so default to false
        boolean isPowerUp = false;

        return new NextShapeInfo(
                shape,
                0, // position not used in preview
                isPowerUp,
                typeName
        );
    }

    private static String getTypeName(int typeId) {
        return switch (typeId) {
            case 1 -> "O";
            case 2 -> "I";
            case 3 -> "T";
            case 4 -> "S";
            case 5 -> "Z";
            case 6 -> "J";
            case 7 -> "L";
            default -> "Unknown";
        };
    }

    /**
     * Alternative factory method that accepts type ID directly
     */
    public static NextShapeInfo fromShapeAndType(int[][] shape, int typeId) {
        String typeName = getTypeName(typeId);
        return new NextShapeInfo(shape, 0, false, typeName);
    }

    /**
     * Factory method for power-up pieces
     */
    public static NextShapeInfo createPowerUpPiece(int[][] shape, String powerUpName) {
        return new NextShapeInfo(shape, 0, true, powerUpName);
    }

    /**
     * Get the color for this shape using ViewData's color mapping
     */
    public Color getBrickColor() {
        int typeId = extractTypeIdFromShape(shape);
        return ViewData.getFillColor(typeId);
    }

    /**
     * Extract type ID from the shape matrix as fallback
     */
    private static int extractTypeIdFromShape(int[][] shape) {
        if (shape == null || shape.length == 0) return 0;

        // Look for the first non-zero value in the shape
        for (int[] row : shape) {
            for (int cell : row) {
                if (cell != 0) {
                    return cell;
                }
            }
        }
        return 0;
    }

    @Override
    public String toString() {
        return String.format("NextShapeInfo{type=%s, powerUp=%s, size=%dx%d}",
                brickTypeName, isPowerUp, shape.length, shape[0].length);
    }
}