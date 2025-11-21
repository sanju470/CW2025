package com.comp2042;

public final class DownData {
    private final ClearRow clearRow;
    private final ViewData viewData;
    private final ViewData nextBrickViewData; // new field
    private final int[][] boardMatrix;

    public DownData(ClearRow clearRow, ViewData viewData, ViewData nextBrickViewData, int[][] boardMatrix) {
        this.clearRow = clearRow;
        this.viewData = viewData;
        this.nextBrickViewData = nextBrickViewData; // initialize new field
        this.boardMatrix = boardMatrix;
    }

    public ClearRow getClearRow() {
        return clearRow;
    }

    public ViewData getViewData() {
        return viewData;
    }

    public ViewData getNextBrickViewData() {  // new getter
        return nextBrickViewData;
    }

    public int[][] getBoardMatrix() {
        return boardMatrix;
    }
}
