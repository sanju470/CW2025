package com.comp2042;

import javafx.scene.paint.Color;

/**
 * ViewData class represents the visual state of a Tetris brick for rendering.
 * Contains information about brick shape, position, colors, and rendering properties.
 * This is a data transfer object used between game logic and UI rendering.
 */
public final class ViewData {

    // Brick visual properties
    private final int[][] shape;      // 2D array representing brick shape (0=empty, 1=occupied)
    private final int x;              // Current X position on game board
    private final int y;              // Current Y position on game board
    private final int ghostY;         // Y position for ghost piece (predicted landing position)
    private final boolean isLocked;   // Whether the brick is locked in place on the board
    private final int brickType;      // Type identifier for the brick (0-7 for different shapes)

    /**
     * Constructs a complete ViewData object with all brick properties.
     *
     * @param shape    2D array representing the brick's shape
     * @param x        X-coordinate on the game board
     * @param y        Y-coordinate on the game board
     * @param ghostY   Y-coordinate for ghost piece visualization
     * @param brickType Type identifier for brick coloring
     * @param isLocked Whether brick is locked/fixed in place
     * @throws NullPointerException if shape array is null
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
     * Constructs a basic ViewData object without ghost piece or locking.
     * Used for simple brick visualizations.
     *
     * @param shape 2D array representing the brick's shape
     * @param x     X-coordinate on the game board
     * @param y     Y-coordinate on the game board
     */
    public ViewData(int[][] shape, int x, int y) {
        this(shape, x, y, y, 0, false);
    }

    /**
     * Gets the brick's shape array.
     *
     * @return 2D int array representing brick shape
     */
    public int[][] getShape() {
        return shape;
    }

    /**
     * Alternative name for getShape() - returns the same brick shape data.
     *
     * @return 2D int array representing brick shape
     */
    public int[][] getBrickData() {
        return shape;
    }

    /**
     * Gets the brick's X position on the game board.
     *
     * @return X-coordinate
     */
    public int getX() {
        return x;
    }

    /**
     * Gets the brick's Y position on the game board.
     *
     * @return Y-coordinate
     */
    public int getY() {
        return y;
    }

    /**
     * Gets the ghost piece's Y position.
     * Ghost piece shows where the brick will land.
     *
     * @return Y-coordinate for ghost piece
     */
    public int getGhostY() {
        return ghostY;
    }

    /**
     * Checks if the brick is locked/fixed in place on the board.
     * Locked bricks cannot be moved by the player.
     *
     * @return True if brick is locked, false otherwise
     */
    public boolean isLocked() {
        return isLocked;
    }

    /**
     * Gets the brick type identifier.
     * Used to determine colors and sometimes behavior.
     *
     * @return Brick type ID (0-7)
     */
    public int getBrickType() {
        return brickType;
    }

    /**
     * Static method to get fill color based on brick type.
     * Maps brick type IDs to specific colors for Tetris pieces.
     *
     * @param typeId Brick type identifier (0-7)
     * @return Color for the brick type
     */
    public static Color getFillColor(int typeId) {
        switch (typeId) {
            case 0:  return Color.rgb(25, 25, 35);  // Background/empty cell
            case 1:  return Color.CYAN;             // I-piece
            case 2:  return Color.BLUE;             // J-piece
            case 3:  return Color.ORANGE;           // L-piece
            case 4:  return Color.YELLOW;           // O-piece (square)
            case 5:  return Color.GREEN;            // S-piece
            case 6:  return Color.PURPLE;           // T-piece
            case 7:  return Color.RED;              // Z-piece
            default: return Color.WHITE;            // Fallback color
        }
    }

    /**
     * Gets the primary fill color for this specific brick.
     * Determines color based on brickType.
     *
     * @return Fill color for the brick
     */
    public Color getBrickColor() {
        Color color = getFillColor(brickType);
        return color;
    }

    /**
     * Gets the color for the ghost piece representation.
     * Ghost piece is semi-transparent version of brick color.
     *
     * @return Semi-transparent ghost color
     */
    public Color getGhostColor() {
        Color baseColor = getFillColor(brickType);
        return baseColor.deriveColor(0, 1, 1, 0.3);  // 30% opacity
    }

    /**
     * Gets the stroke/border color for the brick.
     * Creates a darker version of the brick color for contrast.
     *
     * @return Stroke color for brick borders
     */
    public Color getStrokeColor() {
        Color baseColor = getFillColor(brickType);
        return baseColor.deriveColor(0, 0.8, 0.6, 1.0);  // Darker, less saturated
    }
}