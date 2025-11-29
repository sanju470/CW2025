package com.comp2042;

import javafx.scene.paint.Color;

/**
 * ViewData stores the shape and position of the current Tetris brick,
 * including its ghost landing Y position and locked status.
 * Now includes color mapping logic for better separation of concerns.
 */
public final class ViewData {

    // Brick matrix
    private final int[][] shape;

    // Brick position
    private final int x;
    private final int y;

    // Ghost landing Y
    private final int ghostY;

    // Locked status
    private final boolean isLocked;

    // Brick type (optional for GUI color mapping)
    private final int brickType;

    /**
     * Full constructor with ghostY and locked status.
     *
     * @param shape     the brick shape data
     * @param x         brick x-position on board
     * @param y         brick y-position on board
     * @param ghostY    ghost brick y-position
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
     * @param x     brick x-position
     * @param y     brick y-position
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

    /** Brick X position on the board */
    public int getX() {
        return x;
    }

    /** Brick Y position on the board */
    public int getY() {
        return y;
    }

    /** Ghost landing Y */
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
    // Color Mapping Logic
    // ============================

    /**
     * Maps brick type ID to JavaFX Color.
     * This centralizes color logic for consistency across the application.
     *
     * @param typeId the brick type identifier (0-7)
     * @return corresponding JavaFX Color
     */
    public static Color getFillColor(int typeId) {
        return switch (typeId) {
            case 0 -> Color.TRANSPARENT;
            case 1 -> Color.AQUA;
            case 2 -> Color.BLUEVIOLET;
            case 3 -> Color.DARKGREEN;
            case 4 -> Color.YELLOW;
            case 5 -> Color.RED;
            case 6 -> Color.BEIGE;
            case 7 -> Color.BURLYWOOD;
            default -> Color.WHITE;
        };
    }

    /**
     * Gets the color for this specific brick instance.
     * Uses the brick's type ID for color mapping.
     *
     * @return JavaFX Color for this brick
     */
    public Color getBrickColor() {
        return getFillColor(brickType);
    }

    /**
     * Gets the ghost color (semi-transparent version) for this brick.
     *
     * @return semi-transparent JavaFX Color for ghost representation
     */
    public Color getGhostColor() {
        return getFillColor(brickType).deriveColor(0, 1, 1, 0.25);
    }

    /**
     * Gets the stroke color for this brick.
     *
     * @return stroke Color for brick outline
     */
    public Color getStrokeColor() {
        return getFillColor(brickType).deriveColor(0, 1, 0.7, 0.4);
    }
}