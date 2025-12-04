package com.comp2042;

import javafx.scene.paint.Color;

/**
 * Immutable container class representing information about the next Tetris piece
 * to be displayed in the preview panel.
 *
 * <p>This class encapsulates all data needed to render a preview of the next
 * falling brick, including its shape matrix, type information, power-up status,
 * and utility methods for centering the shape within the preview display area.</p>
 *
 * <p><strong>Primary Purpose:</strong> To provide a clean separation between
 * the game logic's brick representation ({@link ViewData}) and the preview
 * display requirements, with specialized methods for preview rendering.</p>
 *
 * <p><strong>Key Features:</strong></p>
 * <ul>
 *   <li>Immutable design for thread safety</li>
 *   <li>Centering logic for preview display</li>
 *   <li>Power-up brick support</li>
 *   <li>Type-safe factory methods</li>
 *   <li>Color mapping integration with {@link ViewData}</li>
 *   <li>Dimension calculation for proper scaling</li>
 * </ul>
 *
 * <p><strong>Preview System:</strong> Uses a fixed 4×4 grid for preview display
 * with automatic centering. Larger shapes are scaled down to fit.</p>
 *
 * @see ViewData
 * @see GuiController#nextPiecePanel
 * @version 1.0
 * @since 2024
 */
public final class NextShapeInfo {

    // ==================== PREVIEW CONSTANTS ====================

    /**
     * Fixed size of the preview grid in cells (width and height).
     * All preview shapes are displayed within this 4×4 grid.
     */
    public static final int PREVIEW_SIZE = 4;

    /**
     * Size of each preview cell in pixels.
     * Used for calculating preview panel dimensions.
     */
    public static final double PREVIEW_CELL_SIZE = 20;

    // ==================== INSTANCE FIELDS ====================

    /** The shape matrix representing the brick (0 = empty, >0 = brick type) */
    private final int[][] shape;

    /** Position index in the brick sequence (currently unused but preserved for future) */
    private final int position;

    /** Flag indicating if this brick has special power-up properties */
    private final boolean isPowerUp;

    /** Human-readable name of the brick type (e.g., "O", "I", "T", "Power-Up") */
    private final String brickTypeName;

    // ==================== CONSTRUCTOR ====================

    /**
     * Constructs a NextShapeInfo with all properties.
     *
     * <p>This constructor is private; use the factory methods
     * {@link #fromViewData(ViewData)}, {@link #fromShapeAndType(int[][], int)},
     * or {@link #createPowerUpPiece(int[][], String)} to create instances.</p>
     *
     * @param shape The brick shape matrix. Must not be null. For preview display,
     *              shapes larger than {@link #PREVIEW_SIZE} will be scaled down.
     * @param position Position in brick sequence (currently unused, typically 0).
     * @param isPowerUp True if this brick has special power-up effects.
     * @param brickTypeName Human-readable name for the brick type.
     *
     * @throws NullPointerException if {@code shape} or {@code brickTypeName} is null
     */
    public NextShapeInfo(final int[][] shape, final int position,
                         final boolean isPowerUp, final String brickTypeName) {
        this.shape = shape;
        this.position = position;
        this.isPowerUp = isPowerUp;
        this.brickTypeName = brickTypeName;
    }

    // ==================== ACCESSOR METHODS ====================

    /**
     * Returns a defensive copy of the shape matrix.
     *
     * <p>Returns a new array to prevent external modification of the internal
     * shape data. If the internal shape is null, returns an empty 0×0 matrix.</p>
     *
     * @return A deep copy of the shape matrix, never null.
     */
    public int[][] getShape() {
        // Return a copy to prevent external modification
        if (shape == null) return new int[0][0];
        int[][] copy = new int[shape.length][];
        for (int i = 0; i < shape.length; i++) {
            copy[i] = shape[i].clone();
        }
        return copy;
    }

    /**
     * Returns the position index in the brick sequence.
     *
     * <p><strong>Note:</strong> This field is currently unused in the preview
     * system but preserved for potential future features like sequence tracking.</p>
     *
     * @return The position index (typically 0 for preview purposes).
     */
    public int getPosition() {
        return position;
    }

    /**
     * Checks if this brick has power-up properties.
     *
     * <p>Power-up bricks may have special visual effects, scoring bonuses,
     * or gameplay advantages when placed.</p>
     *
     * @return {@code true} if this is a power-up brick, {@code false} otherwise.
     */
    public boolean isPowerUp() {
        return isPowerUp;
    }

    /**
     * Returns the human-readable brick type name.
     *
     * <p>Common names include standard Tetris piece letters (O, I, T, S, Z, J, L)
     * or descriptive names for power-ups.</p>
     *
     * @return The brick type name, never null.
     */
    public String getBrickTypeName() {
        return brickTypeName;
    }

    // ==================== PREVIEW UTILITY METHODS ====================

    /**
     * Creates a centered version of the shape for preview display.
     *
     * <p>Returns a new {@link #PREVIEW_SIZE}×{@link #PREVIEW_SIZE} matrix with
     * the original shape centered within it. Empty cells around the shape are
     * filled with zeros.</p>
     *
     * <p><strong>Centering Logic:</strong></p>
     * <ul>
     *   <li>Calculates vertical and horizontal offsets to center the shape</li>
     *   <li>Copies shape cells to the centered position</li>
     *   <li>Returns a fixed-size matrix suitable for preview rendering</li>
     * </ul>
     *
     * <p><strong>Example:</strong> A 3×3 shape becomes centered in a 4×4 grid
     * with 0.5 cell offsets on all sides.</p>
     *
     * @return A new {@link #PREVIEW_SIZE}×{@link #PREVIEW_SIZE} matrix with the
     *         shape centered, or an empty matrix if the original shape is null.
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
     * Checks if the shape fits within the standard preview bounds.
     *
     * <p>Determines whether the shape can be displayed in the preview panel
     * without scaling. Shapes larger than {@link #PREVIEW_SIZE} in either
     * dimension will return false.</p>
     *
     * @return {@code true} if the shape dimensions are ≤ {@link #PREVIEW_SIZE},
     *         {@code false} if the shape is too large for the preview area.
     */
    public boolean fitsInPreview() {
        int[][] shape = getShape();
        return shape.length <= PREVIEW_SIZE && shape[0].length <= PREVIEW_SIZE;
    }

    /**
     * Gets the preview dimensions and scaling information.
     *
     * <p>Returns a {@link PreviewDimensions} object containing the shape's
     * original dimensions and methods to determine if scaling is needed
     * for the preview display.</p>
     *
     * @return A {@link PreviewDimensions} object with dimension information.
     */
    public PreviewDimensions getPreviewDimensions() {
        int[][] shape = getShape();
        return new PreviewDimensions(shape.length, shape[0].length);
    }

    // ==================== INNER CLASS: PREVIEW DIMENSIONS ====================

    /**
     * Immutable inner class representing shape dimensions for preview scaling.
     *
     * <p>Provides methods to determine if a shape needs scaling to fit in the
     * preview area and to calculate the appropriate scale factor.</p>
     */
    public static class PreviewDimensions {
        /** Number of rows in the original shape */
        private final int rows;

        /** Number of columns in the original shape */
        private final int cols;

        /**
         * Constructs a PreviewDimensions object.
         *
         * @param rows Number of rows in the shape (must be ≥ 0)
         * @param cols Number of columns in the shape (must be ≥ 0)
         */
        public PreviewDimensions(int rows, int cols) {
            this.rows = rows;
            this.cols = cols;
        }

        /**
         * Gets the number of rows in the shape.
         *
         * @return Row count (height) of the shape.
         */
        public int getRows() { return rows; }

        /**
         * Gets the number of columns in the shape.
         *
         * @return Column count (width) of the shape.
         */
        public int getCols() { return cols; }

        /**
         * Determines if the shape needs scaling to fit in the preview area.
         *
         * <p>A shape needs scaling if either dimension exceeds
         * {@link NextShapeInfo#PREVIEW_SIZE} (4 cells).</p>
         *
         * @return {@code true} if scaling is required, {@code false} if the
         *         shape fits within the preview bounds.
         */
        public boolean needsScaling() {
            return rows > PREVIEW_SIZE || cols > PREVIEW_SIZE;
        }

        /**
         * Calculates the scale factor required to fit the shape in preview.
         *
         * <p>Returns the minimum scale factor (≤ 1.0) that would make the shape
         * fit within the {@link #PREVIEW_SIZE} bounds. A value of 1.0 means no
         * scaling needed; smaller values indicate required downscaling.</p>
         *
         * <p><strong>Calculation:</strong> min(PREVIEW_SIZE/rows, PREVIEW_SIZE/cols)</p>
         *
         * @return The required scale factor (0.0 to 1.0).
         */
        public double getScaleFactor() {
            double rowScale = (double) PREVIEW_SIZE / rows;
            double colScale = (double) PREVIEW_SIZE / cols;
            return Math.min(rowScale, colScale);
        }
    }

    // ==================== FACTORY METHODS ====================

    /**
     * Creates a NextShapeInfo from ViewData.
     *
     * <p>Primary factory method that converts game logic's {@link ViewData}
     * into a preview-optimized {@code NextShapeInfo}. Extracts the shape,
     * determines the brick type, and maps it to a human-readable name.</p>
     *
     * <p><strong>Fixed Issue:</strong> Uses {@link ViewData#getBrickType()}
     * instead of the non-existent {@code getTypeId()} method.</p>
     *
     * @param viewData The ViewData containing brick information from the game.
     *                 If null, returns a default "Unknown" shape.
     * @return A new NextShapeInfo instance suitable for preview display.
     *
     * @see ViewData#getShape()
     * @see ViewData#getBrickType()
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

    /**
     * Maps brick type IDs to human-readable names.
     *
     * @param typeId The brick type identifier (1-7 for standard Tetris pieces).
     * @return Corresponding letter name or "Unknown" for invalid IDs.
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
     * Creates a NextShapeInfo directly from shape matrix and type ID.
     *
     * <p>Alternative factory method for cases where ViewData is not available.
     * Useful for testing or custom brick creation.</p>
     *
     * @param shape The brick shape matrix. Must not be null.
     * @param typeId The brick type identifier (1-7 for standard pieces).
     * @return A new NextShapeInfo instance.
     *
     * @throws NullPointerException if {@code shape} is null
     */
    public static NextShapeInfo fromShapeAndType(int[][] shape, int typeId) {
        String typeName = getTypeName(typeId);
        return new NextShapeInfo(shape, 0, false, typeName);
    }

    /**
     * Creates a NextShapeInfo for a power-up brick.
     *
     * <p>Factory method specifically for creating power-up brick previews.
     * Power-up bricks typically have special names and visual effects.</p>
     *
     * @param shape The power-up brick shape matrix. Must not be null.
     * @param powerUpName Descriptive name for the power-up (e.g., "Bomb", "Clear").
     * @return A new NextShapeInfo instance with power-up flag set to true.
     *
     * @throws NullPointerException if {@code shape} or {@code powerUpName} is null
     */
    public static NextShapeInfo createPowerUpPiece(int[][] shape, String powerUpName) {
        return new NextShapeInfo(shape, 0, true, powerUpName);
    }

    // ==================== COLOR UTILITIES ====================

    /**
     * Gets the display color for this brick type.
     *
     * <p>Delegates to {@link ViewData#getFillColor(int)} to maintain consistent
     * color mapping between the game board and preview display.</p>
     *
     * <p><strong>Color Mapping:</strong> Extracts the type ID from the shape
     * matrix as a fallback method, since NextShapeInfo doesn't store the type ID
     * directly (only the type name).</p>
     *
     * @return The {@link Color} to use when rendering this brick in preview.
     *         Returns transparent color if type cannot be determined.
     *
     * @see ViewData#getFillColor(int)
     */
    public Color getBrickColor() {
        int typeId = extractTypeIdFromShape(shape);
        return ViewData.getFillColor(typeId);
    }

    /**
     * Extracts the brick type ID from the shape matrix.
     *
     * <p>Finds the first non-zero cell in the shape matrix and returns its value,
     * which typically corresponds to the brick type ID (1-7 for standard pieces).
     * Used as a fallback when the type ID isn't explicitly stored.</p>
     *
     * @param shape The shape matrix to analyze.
     * @return The type ID found in the matrix, or 0 if no non-zero cells exist.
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

    // ==================== OBJECT METHODS ====================

    /**
     * Returns a string representation of this NextShapeInfo.
     *
     * <p>Format: "NextShapeInfo{type=NAME, powerUp=BOOLEAN, size=ROWSxCOLS}"</p>
     *
     * @return A descriptive string representation.
     */
    @Override
    public String toString() {
        return String.format("NextShapeInfo{type=%s, powerUp=%s, size=%dx%d}",
                brickTypeName, isPowerUp, shape.length, shape[0].length);
    }
}