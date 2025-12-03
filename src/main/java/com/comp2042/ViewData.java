package com.comp2042;

import javafx.scene.paint.Color;

/**
 * ViewData stores the shape and position of the current Tetris brick,
 * including its ghost landing Y position and locked status.
 * All coordinates are in VISUAL space (0-19 rows, 0-9 columns)
 *
 */
public final class ViewData {

    // Brick matrix
    private final int[][] shape;

    // Brick position (VISUAL coordinates)
    private final int x;
    private final int y;

    // Ghost landing Y (VISUAL coordinates)
    private final int ghostY;

    // Locked status
    private final boolean isLocked;

    // Brick type (optional for GUI color mapping)
    private final int brickType;

    /**
     * Full constructor with ghostY and locked status.
     * All coordinates are in VISUAL space
     *
     * @param shape     the brick shape data
     * @param x         brick x-position on board (VISUAL: 0-9)
     * @param y         brick y-position on board (VISUAL: 0-19)
     * @param ghostY    ghost brick y-position (VISUAL: 0-19)
     * @param brickType brick type ID
     * @param isLocked  if the brick is locked into place
     */
    public ViewData(int[][] shape, int x, int y, int ghostY, int brickType, boolean isLocked) {
        this.shape = shape;
        this.x = x;
        this.y = y;
        this.ghostY = ghostY;
        this.isLocked = isLocked;
        this.brickType = brickType;
    }

    /**
     * Constructor without ghostY (assumes ghostY = y) and not locked.
     * Useful for backward compatibility.
     *
     * @param shape brick shape data
     * @param x     brick x-position (VISUAL)
     * @param y     brick y-position (VISUAL)
     */
    public ViewData(int[][] shape, int x, int y) {
        this(shape, x, y, y, 0, false);
    }

    /** Preferred getter for brick shape */
    public int[][] getShape() {
        return shape;
    }

    /** Legacy getter for existing GuiController */
    public int[][] getBrickData() {
        return shape;
    }

    /** Brick X position on the board (VISUAL: 0-9) */
    public int getX() {
        return x;
    }

    /** Brick Y position on the board (VISUAL: 0-19) */
    public int getY() {
        return y;
    }

    /** Ghost landing Y (VISUAL: 0-19) */
    public int getGhostY() {
        return ghostY;
    }

    /** Locked status */
    public boolean isLocked() {
        return isLocked;
    }

    /** Brick type getter */
    public int getBrickType() {
        return brickType;
    }

    // ============================
    // Enhanced Color Mapping Logic
    // ============================

    /**
     * Maps brick type ID to JavaFX Color.
     * ENHANCED: Better color contrast and visibility
     * MUST MATCH GuiController.getBrickColorForCell() exactly!
     *
     * @param typeId the brick type identifier (0-7)
     * @return corresponding JavaFX Color
     */
    public static Color getFillColor(int typeId) {
        switch (typeId) {
            case 0:  return Color.rgb(25, 25, 35);  // EMPTY CELL: Dark background - GOOD CONTRAST
            case 1:  return Color.CYAN;             // I - Bright Cyan
            case 2:  return Color.BLUE;             // J - Bright Blue
            case 3:  return Color.ORANGE;           // L - Bright Orange
            case 4:  return Color.YELLOW;           // O - Bright Yellow
            case 5:  return Color.GREEN;            // S - Bright Green
            case 6:  return Color.PURPLE;           // T - Bright Purple
            case 7:  return Color.RED;              // Z - Bright Red
            default: return Color.WHITE;            // Fallback - should never happen
        }
    }

    /**
     * Gets the color for this specific brick instance.
     * Uses the brick's type ID for color mapping.
     *
     * @return JavaFX Color for this brick
     */
    public Color getBrickColor() {
        Color color = getFillColor(brickType);
        return color;
    }

    /**
     * Gets the ghost color (semi-transparent version) for this brick.
     *
     * @return semi-transparent JavaFX Color for ghost representation
     */
    public Color getGhostColor() {
        Color baseColor = getFillColor(brickType);
        // Ensure ghost is visible but transparent
        return baseColor.deriveColor(0, 1, 1, 0.3); // 30% opacity
    }

    /**
     * Gets the stroke color for this brick.
     *
     * @return stroke Color for brick outline
     */
    public Color getStrokeColor() {
        Color baseColor = getFillColor(brickType);
        // Darker version for outline
        return baseColor.deriveColor(0, 0.8, 0.6, 1.0);
    }
}