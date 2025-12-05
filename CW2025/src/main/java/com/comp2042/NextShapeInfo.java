package com.comp2042;

import javafx.scene.paint.Color;

/**
 * Container class for next brick preview information.
 * Handles shape data, positioning, power-up status, and preview rendering.
 * Provides utilities for centering shapes in the preview display.
 */
public final class NextShapeInfo {

    /** Default size of the preview grid in cells (4x4) */
    public static final int PREVIEW_SIZE = 4;

    /** Default size of each preview cell in pixels */
    public static final double PREVIEW_CELL_SIZE = 20;

    private final int[][] shape;
    private final int position;
    private final boolean isPowerUp;
    private final String brickTypeName;

    /**
     * Constructs a NextShapeInfo with shape data and metadata.
     *
     * @param shape The brick shape matrix (0=empty, 1-7=brick types)
     * @param position Position index (for rotation states, typically 0 for preview)
     * @param isPowerUp Whether this is a special power-up brick
     * @param brickTypeName Human-readable name of the brick type (e.g., "I", "T", "Bomb")
     */
    public NextShapeInfo(final int[][] shape, final int position,
                         final boolean isPowerUp, final String brickTypeName) {
        this.shape = shape;
        this.position = position;
        this.isPowerUp = isPowerUp;
        this.brickTypeName = brickTypeName;
    }

    /**
     * Gets a defensive copy of the shape matrix.
     *
     * @return Copy of the shape matrix, or empty matrix if shape is null
     */
    public int[][] getShape() {
        if (shape == null) return new int[0][0];
        int[][] copy = new int[shape.length][];
        for (int i = 0; i < shape.length; i++) {
            copy[i] = shape[i].clone();
        }
        return copy;
    }

    /**
     * Gets the position/rotation index of the shape.
     *
     * @return Position index (typically 0 for preview display)
     */
    public int getPosition() {
        return position;
    }

    /**
     * Checks if this brick is a power-up.
     *
     * @return true if this is a power-up brick, false for regular brick
     */
    public boolean isPowerUp() {
        return isPowerUp;
    }

    /**
     * Gets the human-readable brick type name.
     *
     * @return Brick type name (e.g., "I", "T", "Bomb", "LineClearer")
     */
    public String getBrickTypeName() {
        return brickTypeName;
    }

    /**
     * Centers the shape within a PREVIEW_SIZE x PREVIEW_SIZE grid.
     * Used to ensure shapes are properly positioned in the preview display.
     *
     * @return 4x4 matrix with centered shape, or empty matrix if shape doesn't fit
     */
    public int[][] getCenteredPreviewShape() {
        int[][] originalShape = getShape();
        int rows = originalShape.length;
        int cols = originalShape[0].length;

        int[][] centered = new int[PREVIEW_SIZE][PREVIEW_SIZE];

        // Calculate offsets to center the shape
        int rowOffset = (PREVIEW_SIZE - rows) / 2;
        int colOffset = (PREVIEW_SIZE - cols) / 2;

        // Copy shape to centered position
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
     * Checks if the shape fits within the standard preview size.
     *
     * @return true if shape dimensions are ≤ PREVIEW_SIZE, false otherwise
     */
    public boolean fitsInPreview() {
        int[][] shape = getShape();
        return shape.length <= PREVIEW_SIZE && shape[0].length <= PREVIEW_SIZE;
    }

    /**
     * Gets the dimensions of the shape for preview scaling calculations.
     *
     * @return PreviewDimensions object containing rows and columns
     */
    public PreviewDimensions getPreviewDimensions() {
        int[][] shape = getShape();
        return new PreviewDimensions(shape.length, shape[0].length);
    }

    /**
     * Inner class representing preview dimensions for next shape display.
     * Provides row and column information for proper scaling of shape previews.
     */
    public static class PreviewDimensions {
        private final int rows;
        private final int cols;

        /**
         * Constructs PreviewDimensions with specific rows and columns.
         *
         * @param rows Number of rows in the shape
         * @param cols Number of columns in the shape
         */
        public PreviewDimensions(int rows, int cols) {
            this.rows = rows;
            this.cols = cols;
        }

        /**
         * Gets the number of rows in the shape.
         *
         * @return Number of rows in the shape
         */
        public int getRows() { return rows; }

        /**
         * Gets the number of columns in the shape.
         *
         * @return Number of columns in the shape
         */
        public int getCols() { return cols; }

        /**
         * Checks if the shape needs scaling to fit in the preview.
         *
         * @return true if shape dimensions exceed PREVIEW_SIZE, false otherwise
         */
        public boolean needsScaling() {
            return rows > PREVIEW_SIZE || cols > PREVIEW_SIZE;
        }

        /**
         * Calculates the scale factor needed to fit the shape in preview.
         *
         * @return Scale factor (≤ 1.0) to maintain aspect ratio
         */
        public double getScaleFactor() {
            double rowScale = (double) PREVIEW_SIZE / rows;
            double colScale = (double) PREVIEW_SIZE / cols;
            return Math.min(rowScale, colScale); // Maintain aspect ratio
        }
    }

    /**
     * Creates a NextShapeInfo from ViewData.
     *
     * @param viewData The ViewData containing brick information
     * @return NextShapeInfo instance, or default "Unknown" if viewData is null
     */
    public static NextShapeInfo fromViewData(ViewData viewData) {
        if (viewData == null) {
            return new NextShapeInfo(new int[0][0], 0, false, "Unknown");
        }

        int[][] shape = viewData.getShape();
        int brickType = viewData.getBrickType();
        String typeName = getTypeName(brickType);

        boolean isPowerUp = false;

        return new NextShapeInfo(
                shape,
                0, // Default position for preview
                isPowerUp,
                typeName
        );
    }

    /**
     * Maps brick type ID to human-readable name.
     *
     * @param typeId The brick type identifier (1-7)
     * @return Corresponding brick type name, or "Unknown" for invalid IDs
     */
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
     * Creates a NextShapeInfo from shape matrix and type ID.
     *
     * @param shape The shape matrix
     * @param typeId The brick type identifier (1-7)
     * @return NextShapeInfo instance with type name derived from typeId
     */
    public static NextShapeInfo fromShapeAndType(int[][] shape, int typeId) {
        String typeName = getTypeName(typeId);
        return new NextShapeInfo(shape, 0, false, typeName);
    }

    /**
     * Creates a NextShapeInfo for a power-up brick.
     *
     * @param shape The power-up brick shape
     * @param powerUpName Human-readable name of the power-up
     * @return NextShapeInfo with isPowerUp=true
     */
    public static NextShapeInfo createPowerUpPiece(int[][] shape, String powerUpName) {
        return new NextShapeInfo(shape, 0, true, powerUpName);
    }

    /**
     * Gets the color associated with this brick type.
     *
     * @return Color for the brick, or default if type cannot be determined
     */
    public Color getBrickColor() {
        int typeId = extractTypeIdFromShape(shape);
        return ViewData.getFillColor(typeId);
    }

    /**
     * Extracts the brick type ID from the shape matrix by finding the first non-zero cell.
     *
     * @param shape The shape matrix to analyze
     * @return Brick type ID (1-7), or 0 if shape is empty or all zeros
     */
    private static int extractTypeIdFromShape(int[][] shape) {
        if (shape == null || shape.length == 0) return 0;

        for (int[] row : shape) {
            for (int cell : row) {
                if (cell != 0) {
                    return cell;
                }
            }
        }
        return 0;
    }

    /**
     * Returns a string representation of the NextShapeInfo.
     *
     * @return String in format: "NextShapeInfo{type=TYPE, powerUp=BOOLEAN, size=ROWSxCOLS}"
     */
    @Override
    public String toString() {
        return String.format("NextShapeInfo{type=%s, powerUp=%s, size=%dx%d}",
                brickTypeName, isPowerUp, shape.length, shape[0].length);
    }
}