package com.comp2042;

import javafx.scene.paint.Color;

/**
 * ViewData stores the shape and position of the current Tetris brick,
 * including its ghost landing Y position and locked status.
 *
 * <p>This class encapsulates all the data needed to render a Tetris brick
 * on the game board, including visual coordinates, shape data, color
 * information, and ghost piece positioning. All coordinates are in
 * VISUAL space (0-19 rows, 0-9 columns).</p>
 *
 * <p>Key features include:</p>
 * <ul>
 *   <li>Visual coordinate storage (transformed from logical coordinates)</li>
 *   <li>Ghost piece positioning for drop preview</li>
 *   <li>Color mapping for different brick types</li>
 *   <li>Locked status tracking</li>
 *   <li>Backward compatibility with legacy code</li>
 * </ul>
 *
 * <p>This class works in conjunction with the GuiController to ensure
 * consistent color mapping between logical brick types and visual
 * representation.</p>
 *
 * @author COMP2042 Team
 * @version 1.0
 * @see GuiController
 * @see SimpleBoard
 */
public final class ViewData {

    /** The shape matrix of the brick (2D array of type IDs) */
    private final int[][] shape;

    /** Brick X position on the board in VISUAL coordinates (0-9 columns) */
    private final int x;

    /** Brick Y position on the board in VISUAL coordinates (0-19 rows) */
    private final int y;

    /** Ghost brick Y position in VISUAL coordinates (0-19 rows) */
    private final int ghostY;

    /** Flag indicating whether the brick is locked into place */
    private final boolean isLocked;

    /** Brick type identifier (0-7) used for color mapping */
    private final int brickType;

    /**
     * Full constructor with all brick data including ghost position and locked status.
     * All coordinates should be in VISUAL space (0-19 rows, 0-9 columns).
     *
     * @param shape     the brick shape data as a 2D array of type IDs
     * @param x         brick X-position on board (VISUAL: 0-9 columns)
     * @param y         brick Y-position on board (VISUAL: 0-19 rows)
     * @param ghostY    ghost brick Y-position (VISUAL: 0-19 rows)
     * @param brickType brick type identifier (0-7)
     * @param isLocked  true if the brick is locked into place, false otherwise
     * @throws NullPointerException if shape is null
     */
    public ViewData(int[][] shape, int x, int y, int ghostY, int brickType, boolean isLocked) {
        if (shape == null) {
            throw new NullPointerException("Shape array cannot be null");
        }
        this.shape = shape;
        this.x = x;
        this.y = y;
        this.ghostY = ghostY;
        this.isLocked = isLocked;
        this.brickType = brickType;
    }

    /**
     * Constructor without ghostY (assumes ghostY = y) and default locked status (false).
     * Provided for backward compatibility with legacy code.
     *
     * @param shape brick shape data as a 2D array of type IDs
     * @param x     brick X-position in VISUAL coordinates
     * @param y     brick Y-position in VISUAL coordinates
     * @throws NullPointerException if shape is null
     */
    public ViewData(int[][] shape, int x, int y) {
        this(shape, x, y, y, 0, false);
    }

    /**
     * Gets the brick shape matrix.
     * This is the preferred getter for new code.
     *
     * @return the brick shape data as a 2D array of type IDs
     */
    public int[][] getShape() {
        return shape;
    }

    /**
     * Legacy getter for existing GuiController compatibility.
     * Returns the same data as getShape().
     *
     * @return the brick shape data as a 2D array of type IDs
     */
    public int[][] getBrickData() {
        return shape;
    }

    /**
     * Gets the brick X position on the board.
     * Coordinates are in VISUAL space (0-9 columns).
     *
     * @return brick X-position (0-9)
     */
    public int getX() {
        return x;
    }

    /**
     * Gets the brick Y position on the board.
     * Coordinates are in VISUAL space (0-19 rows).
     *
     * @return brick Y-position (0-19)
     */
    public int getY() {
        return y;
    }

    /**
     * Gets the ghost brick Y position.
     * This represents where the brick would land if dropped immediately.
     * Coordinates are in VISUAL space (0-19 rows).
     *
     * @return ghost brick Y-position (0-19)
     */
    public int getGhostY() {
        return ghostY;
    }

    /**
     * Checks whether the brick is locked into place.
     * A locked brick cannot be moved or rotated further.
     *
     * @return true if the brick is locked, false otherwise
     */
    public boolean isLocked() {
        return isLocked;
    }

    /**
     * Gets the brick type identifier.
     * Used for color mapping and brick identification.
     *
     * @return brick type identifier (0-7)
     */
    public int getBrickType() {
        return brickType;
    }

    // ============================
    // Enhanced Color Mapping Logic
    // ============================

    /**
     * Maps brick type ID to JavaFX Color with enhanced contrast and visibility.
     * This method MUST match GuiController.getBrickColorForCell() exactly
     * to ensure consistent visual representation.
     *
     * <p>Color mapping:</p>
     * <ul>
     *   <li>0: Empty cell - dark background for contrast</li>
     *   <li>1: I-piece - Bright Cyan</li>
     *   <li>2: J-piece - Bright Blue</li>
     *   <li>3: L-piece - Bright Orange</li>
     *   <li>4: O-piece - Bright Yellow</li>
     *   <li>5: S-piece - Bright Green</li>
     *   <li>6: T-piece - Bright Purple</li>
     *   <li>7: Z-piece - Bright Red</li>
     * </ul>
     *
     * @param typeId the brick type identifier (0-7)
     * @return corresponding JavaFX Color
     * @see GuiController#getBrickColorForCell(int)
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
     * Creates a partially transparent version of the brick color for
     * ghost piece representation.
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
     * Creates a darker version of the brick color suitable for outlines
     * and borders.
     *
     * @return stroke Color for brick outline
     */
    public Color getStrokeColor() {
        Color baseColor = getFillColor(brickType);
        // Darker version for outline
        return baseColor.deriveColor(0, 0.8, 0.6, 1.0);
    }
}