package com.comp2042;

import javafx.animation.*;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents the result of clearing rows on the Tetris board.
 * Includes number of lines removed, the new board state, score bonus, and which rows were cleared.
 * Now includes line clear animation logic.
 * FIXED: Uses VISUAL coordinates (0-19 rows)
 */
public final class ClearRow {

    private final int linesRemoved;
    private final int[][] newMatrix;
    private final int scoreBonus;
    private final List<Integer> clearedRows;

    /**
     * Constructor.
     *
     * @param linesRemoved Number of rows cleared.
     * @param newMatrix The updated board matrix after rows are cleared.
     * @param scoreBonus Bonus points awarded for clearing lines.
     * @param clearedRows List of cleared row indices (from top to bottom).
     */
    public ClearRow(int linesRemoved, int[][] newMatrix, int scoreBonus, List<Integer> clearedRows) {
        this.linesRemoved = linesRemoved;
        this.newMatrix = copyMatrix(newMatrix); // deep copy
        this.scoreBonus = scoreBonus;
        this.clearedRows = new ArrayList<>(clearedRows); // copy to prevent external modification
    }

    public int getLinesRemoved() {
        return linesRemoved;
    }

    public int[][] getNewMatrix() {
        return copyMatrix(newMatrix); // return a deep copy to avoid external changes
    }

    public int getScoreBonus() {
        return scoreBonus;
    }

    public List<Integer> getClearedRows() {
        return new ArrayList<>(clearedRows); // return a copy
    }

    // ============================
    // Line Clear Animation Logic
    // ============================

    /**
     * CRITICAL FIX: Animate line clear with scale and fade effects - uses VISUAL coordinates
     *
     * @param gamePanel The game panel where animation occurs
     * @param displayMatrix The display matrix of rectangles
     * @param hiddenRows Number of hidden rows at the top
     */
    public void animateLineClear(Pane gamePanel, Rectangle[][] displayMatrix, int hiddenRows) {
        if (displayMatrix == null || displayMatrix.length == 0 || clearedRows.isEmpty()) return;

        List<Transition> allTransitions = new ArrayList<>();

        for (int row : clearedRows) {
            // CRITICAL FIX: The row is already in VISUAL coordinates (0-19)
            int visualRow = row;

            // Safety check
            if (visualRow < 0 || visualRow >= displayMatrix.length) {
                System.out.println("DEBUG: Invalid visual row for animation: " + visualRow);
                continue;
            }

            System.out.println("DEBUG: Animating line clear at VISUAL row: " + visualRow);

            List<Transition> rowTransitions = createRowClearAnimations(displayMatrix[visualRow]);
            allTransitions.addAll(rowTransitions);
        }

        if (!allTransitions.isEmpty()) {
            ParallelTransition clearAnimation = new ParallelTransition();
            clearAnimation.getChildren().addAll(allTransitions);
            clearAnimation.play();
        }
    }

    /**
     * Create animations for a single row being cleared
     */
    private List<Transition> createRowClearAnimations(Rectangle[] rowRectangles) {
        List<Transition> transitions = new ArrayList<>();

        for (Rectangle rect : rowRectangles) {
            if (rect == null || rect.getFill() == Color.TRANSPARENT) continue;

            // Scale down animation
            ScaleTransition scaleTransition = new ScaleTransition(Duration.millis(200), rect);
            scaleTransition.setToX(0.01);
            scaleTransition.setToY(0.01);

            // Fade out animation
            FadeTransition fadeTransition = new FadeTransition(Duration.millis(200), rect);
            fadeTransition.setToValue(0);

            // Combine scale and fade
            ParallelTransition cellAnimation = new ParallelTransition(scaleTransition, fadeTransition);
            transitions.add(cellAnimation);
        }

        return transitions;
    }

    /**
     * CRITICAL FIX: Create a sequential animation for multiple line clears (cascade effect) - uses VISUAL coordinates
     */
    public void animateLineClearCascade(Pane gamePanel, Rectangle[][] displayMatrix, int hiddenRows) {
        if (displayMatrix == null || displayMatrix.length == 0 || clearedRows.isEmpty()) return;

        SequentialTransition cascadeAnimation = new SequentialTransition();

        for (int i = 0; i < clearedRows.size(); i++) {
            int row = clearedRows.get(i);

            // CRITICAL FIX: The row is already in VISUAL coordinates (0-19)
            int visualRow = row;

            // Safety check
            if (visualRow < 0 || visualRow >= displayMatrix.length) continue;

            List<Transition> rowTransitions = createRowClearAnimations(displayMatrix[visualRow]);

            if (!rowTransitions.isEmpty()) {
                ParallelTransition rowAnimation = new ParallelTransition();
                rowAnimation.getChildren().addAll(rowTransitions);

                // Add delay for cascade effect
                if (i > 0) {
                    PauseTransition delay = new PauseTransition(Duration.millis(50));
                    cascadeAnimation.getChildren().add(delay);
                }

                cascadeAnimation.getChildren().add(rowAnimation);
            }
        }

        if (!cascadeAnimation.getChildren().isEmpty()) {
            cascadeAnimation.play();
        }
    }

    /**
     * CRITICAL FIX: Create a flash effect for cleared lines - uses VISUAL coordinates
     */
    public void animateLineClearFlash(Pane gamePanel, Rectangle[][] displayMatrix, int hiddenRows) {
        if (displayMatrix == null || displayMatrix.length == 0 || clearedRows.isEmpty()) return;

        List<Transition> flashTransitions = new ArrayList<>();

        for (int row : clearedRows) {
            // CRITICAL FIX: The row is already in VISUAL coordinates (0-19)
            int visualRow = row;

            // Safety check
            if (visualRow < 0 || visualRow >= displayMatrix.length) continue;

            for (Rectangle rect : displayMatrix[visualRow]) {
                if (rect == null || rect.getFill() == Color.TRANSPARENT) continue;

                // Flash animation (brighten and fade)
                FillTransition fillTransition = new FillTransition(Duration.millis(100), rect);
                fillTransition.setToValue(Color.WHITE);

                FillTransition fillBackTransition = new FillTransition(Duration.millis(100), rect);
                fillBackTransition.setToValue((Color) rect.getFill());
                fillBackTransition.setDelay(Duration.millis(100));

                FadeTransition fadeTransition = new FadeTransition(Duration.millis(200), rect);
                fadeTransition.setToValue(0);
                fadeTransition.setDelay(Duration.millis(200));

                SequentialTransition flashAnimation = new SequentialTransition(
                        fillTransition, fillBackTransition, fadeTransition
                );

                flashTransitions.add(flashAnimation);
            }
        }

        if (!flashTransitions.isEmpty()) {
            ParallelTransition flashAnimation = new ParallelTransition();
            flashAnimation.getChildren().addAll(flashTransitions);
            flashAnimation.play();
        }
    }

    /**
     * Get animation type based on number of lines cleared
     */
    public void playAppropriateAnimation(Pane gamePanel, Rectangle[][] displayMatrix, int hiddenRows) {
        if (clearedRows.isEmpty()) return;

        switch (linesRemoved) {
            case 1:
                animateLineClear(gamePanel, displayMatrix, hiddenRows);
                break;
            case 2:
                animateLineClearCascade(gamePanel, displayMatrix, hiddenRows);
                break;
            case 3:
                animateLineClearFlash(gamePanel, displayMatrix, hiddenRows);
                break;
            case 4: // Tetris!
                animateLineClearFlash(gamePanel, displayMatrix, hiddenRows);
                // Additional tetris effect could be added here
                break;
            default:
                animateLineClear(gamePanel, displayMatrix, hiddenRows);
        }
    }

    /**
     * Utility method to deep-copy a 2D int array.
     *
     * @param matrix the original matrix
     * @return a deep copy of the matrix
     */
    private static int[][] copyMatrix(int[][] matrix) {
        if (matrix == null) return null;
        int[][] copy = new int[matrix.length][];
        for (int i = 0; i < matrix.length; i++) {
            copy[i] = matrix[i].clone();
        }
        return copy;
    }

    /**
     * Static utility method to check if any rows were cleared
     */
    public static boolean hasClearedRows(ClearRow clearRow) {
        return clearRow != null && clearRow.getLinesRemoved() > 0;
    }

    /**
     * Static utility method to get cleared row count
     */
    public static int getClearedRowCount(ClearRow clearRow) {
        return clearRow != null ? clearRow.getLinesRemoved() : 0;
    }
}