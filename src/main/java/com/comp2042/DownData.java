package com.comp2042;

public final class DownData {
    private final ClearRow clearRow;
    private final ViewData viewData;
    private final ViewData nextBrickViewData;
    private final int[][] boardMatrix;
    private final boolean locked; // CRITICAL: Add explicit locked field

    public DownData(ClearRow clearRow, ViewData viewData, ViewData nextBrickViewData, int[][] boardMatrix, boolean locked) {
        this.clearRow = clearRow;
        this.viewData = viewData;
        this.nextBrickViewData = nextBrickViewData;
        this.boardMatrix = boardMatrix;
        this.locked = locked; // CRITICAL: Store locked state
    }

    // Constructor for backward compatibility
    public DownData(ClearRow clearRow, ViewData viewData, ViewData nextBrickViewData, int[][] boardMatrix) {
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
     * CRITICAL FIX: Use the stored locked state instead of delegating to ViewData
     */
    public boolean isLocked() {
        return locked;
    }
}