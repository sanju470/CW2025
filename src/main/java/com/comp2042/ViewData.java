package com.comp2042;

/**
 * ViewData stores the shape and position of the current Tetris brick,
 * including its ghost landing Y position and locked status.
 *
 * Maintains both new and legacy getters for backward compatibility.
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
}
