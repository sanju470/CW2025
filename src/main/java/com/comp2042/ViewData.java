package com.comp2042;

/**
 * ViewData stores the shape and position of the current Tetris brick,
 * including its ghost landing Y position.
 *
 * This version includes both:
 *  - getShape()       ← new naming
 *  - getBrickData()   ← legacy method required by GuiController
 *
 * so old GUI code continues to work without modification.
 */
public final class ViewData {

    // Brick matrix
    private final int[][] shape;

    // Brick position
    private final int x;
    private final int y;

    // Ghost landing Y
    private final int ghostY;

    /**
     * Full constructor with ghostY
     *
     * @param shape     the brick shape data
     * @param x         brick x-position on board
     * @param y         brick y-position on board
     * @param ghostY    ghost brick y-position
     * @param brickType brick type ID (for color mapping)
     */
    public ViewData(int[][] shape, int x, int y, int ghostY, int brickType) {
        this.shape = shape;
        this.x = x;
        this.y = y;
        this.ghostY = ghostY;
        // Note: brickType can be stored if needed for GUI color, currently ignored
    }

    /**
     * Legacy constructor without ghostY
     * (for backward compatibility)
     *
     * @param shape the brick shape data
     * @param x     brick x-position on board
     * @param y     brick y-position on board
     */
    public ViewData(int[][] shape, int x, int y) {
        this(shape, x, y, y, 0); // default ghostY to current Y, brickType = 0 (or unused)
    }

    /** New getter (preferred) */
    public int[][] getShape() {
        return shape;
    }

    /** Legacy getter required by existing GuiController */
    public int[][] getBrickData() {
        return shape;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    /** Ghost landing Y getter */
    public int getGhostY() {
        return ghostY;
    }
}
