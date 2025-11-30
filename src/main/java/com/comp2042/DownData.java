package com.comp2042;

/**
 * DownData encapsulates the result of a downward move event.
 * FIXED: Added isLocked flag to properly handle brick locking in GUI
 */
public final class DownData {
    private final ClearRow clearRow;
    private final ViewData viewData;
    private final ViewData nextBrickViewData;
    private final int[][] boardMatrix;
    private final boolean locked; // CRITICAL: Add explicit locked field

    /**
     * Full constructor with lock status
     */
    public DownData(ClearRow clearRow, ViewData viewData, ViewData nextBrickViewData,
                    int[][] boardMatrix, boolean locked) {
        this.clearRow = clearRow;
        this.viewData = viewData;
        this.nextBrickViewData = nextBrickViewData;
        this.boardMatrix = boardMatrix;
        this.locked = locked; // CRITICAL: Store locked state
    }

    /**
     * Legacy constructor (backward compatibility) - assumes not locked
     */
    public DownData(ClearRow clearRow, ViewData viewData, ViewData nextBrickViewData,
                    int[][] boardMatrix) {
        this(clearRow, viewData, nextBrickViewData, boardMatrix, false);
    }

    public ClearRow getClearRow() {
        return clearRow;
    }

    public ViewData getViewData() {
        return viewData;
    }

    public ViewData getNextBrickViewData() {
        return nextBrickViewData;
    }

    public int[][] getBoardMatrix() {
        return boardMatrix;
    }

    /**
     * CRITICAL FIX: Use the stored locked state
     */
    public boolean isLocked() {
        return locked;
    }
}