package com.comp2042;

import javafx.animation.*;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents the result of clearing completed rows in a Tetris game.
 * Contains information about cleared rows, new board state, and scoring bonus.
 * Provides multiple animation methods for visualizing row clears.
 */
public final class ClearRow {

    private final int linesRemoved;
    private final int[][] newMatrix;
    private final int scoreBonus;
    private final List<Integer> clearedRows;

    /**
     * Constructs a ClearRow result with cleared row information.
     *
     * @param linesRemoved Number of rows that were cleared
     * @param newMatrix The updated board matrix after row removal
     * @param scoreBonus Points earned from clearing these rows
     * @param clearedRows List of row indices that were cleared (0-indexed from top)
     */
    public ClearRow(int linesRemoved, int[][] newMatrix, int scoreBonus, List<Integer> clearedRows) {
        this.linesRemoved = linesRemoved;
        this.newMatrix = copyMatrix(newMatrix);
        this.scoreBonus = scoreBonus;
        this.clearedRows = new ArrayList<>(clearedRows);
    }

    /**
     * Gets the number of rows cleared.
     *
     * @return Count of cleared rows
     */
    public int getLinesRemoved() {
        return linesRemoved;
    }

    /**
     * Gets a copy of the new board matrix after row clearing.
     *
     * @return 2D array representing updated board state
     */
    public int[][] getNewMatrix() {
        return copyMatrix(newMatrix);
    }

    /**
     * Gets the score bonus earned from clearing these rows.
     *
     * @return Points awarded for the clear
     */
    public int getScoreBonus() {
        return scoreBonus;
    }

    /**
     * Gets a copy of the list of cleared row indices.
     *
     * @return List of row indices that were cleared
     */
    public List<Integer> getClearedRows() {
        return new ArrayList<>(clearedRows);
    }

    /**
     * Animates a standard row clear with simultaneous cell shrink/fade.
     * All cells in cleared rows shrink and fade simultaneously.
     *
     * @param gamePanel The game panel container for animations
     * @param displayMatrix 2D array of Rectangle objects representing the display
     * @param hiddenRows Number of rows hidden at top (for offset calculation)
     * @param onComplete Callback executed when animation completes
     */
    public void animateLineClear(Pane gamePanel, Rectangle[][] displayMatrix, int hiddenRows, Runnable onComplete) {
        if (displayMatrix == null || displayMatrix.length == 0 || clearedRows.isEmpty()) {
            if (onComplete != null) onComplete.run();
            return;
        }

        List<Transition> allTransitions = new ArrayList<>();

        for (int row : clearedRows) {
            int visualRow = row;
            if (visualRow < 0 || visualRow >= displayMatrix.length) continue;

            List<Transition> rowTransitions = createRowClearAnimations(displayMatrix[visualRow]);
            allTransitions.addAll(rowTransitions);
        }

        if (!allTransitions.isEmpty()) {
            ParallelTransition clearAnimation = new ParallelTransition();
            clearAnimation.getChildren().addAll(allTransitions);

            clearAnimation.setOnFinished(e -> {
                if (onComplete != null) onComplete.run();
            });

            clearAnimation.play();
        } else {
            if (onComplete != null) onComplete.run();
        }
    }

    /**
     * Animates row clears with a cascading effect (top to bottom).
     * Rows clear one after another with a slight delay between each.
     *
     * @param gamePanel The game panel container for animations
     * @param displayMatrix 2D array of Rectangle objects representing the display
     * @param hiddenRows Number of rows hidden at top (for offset calculation)
     * @param onComplete Callback executed when animation completes
     */
    public void animateLineClearCascade(Pane gamePanel, Rectangle[][] displayMatrix, int hiddenRows, Runnable onComplete) {
        if (displayMatrix == null || displayMatrix.length == 0 || clearedRows.isEmpty()) {
            if (onComplete != null) onComplete.run();
            return;
        }

        SequentialTransition cascadeAnimation = new SequentialTransition();

        for (int i = 0; i < clearedRows.size(); i++) {
            int row = clearedRows.get(i);
            int visualRow = row;
            if (visualRow < 0 || visualRow >= displayMatrix.length) continue;

            List<Transition> rowTransitions = createRowClearAnimations(displayMatrix[visualRow]);

            if (!rowTransitions.isEmpty()) {
                ParallelTransition rowAnimation = new ParallelTransition();
                rowAnimation.getChildren().addAll(rowTransitions);

                if (i > 0) {
                    PauseTransition delay = new PauseTransition(Duration.millis(50));
                    cascadeAnimation.getChildren().add(delay);
                }

                cascadeAnimation.getChildren().add(rowAnimation);
            }
        }

        if (!cascadeAnimation.getChildren().isEmpty()) {
            cascadeAnimation.setOnFinished(e -> {
                if (onComplete != null) onComplete.run();
            });
            cascadeAnimation.play();
        } else {
            if (onComplete != null) onComplete.run();
        }
    }

    /**
     * Animates row clears with a flash effect (white flash then fade).
     * Creates a more dramatic visual effect for multi-line clears.
     *
     * @param gamePanel The game panel container for animations
     * @param displayMatrix 2D array of Rectangle objects representing the display
     * @param hiddenRows Number of rows hidden at top (for offset calculation)
     * @param onComplete Callback executed when animation completes
     */
    public void animateLineClearFlash(Pane gamePanel, Rectangle[][] displayMatrix, int hiddenRows, Runnable onComplete) {
        if (displayMatrix == null || displayMatrix.length == 0 || clearedRows.isEmpty()) {
            if (onComplete != null) onComplete.run();
            return;
        }

        List<Transition> flashTransitions = new ArrayList<>();

        for (int row : clearedRows) {
            int visualRow = row;
            if (visualRow < 0 || visualRow >= displayMatrix.length) continue;

            for (Rectangle rect : displayMatrix[visualRow]) {
                if (rect == null || rect.getFill() == Color.TRANSPARENT) continue;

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
            flashAnimation.setOnFinished(e -> {
                if (onComplete != null) onComplete.run();
            });
            flashAnimation.play();
        } else {
            if (onComplete != null) onComplete.run();
        }
    }

    /**
     * Selects and plays an appropriate animation based on number of lines cleared.
     * - 1 line: Standard simultaneous clear
     * - 2 lines: Cascading clear
     * - 3-4 lines: Flash effect
     * - Other: Standard clear
     *
     * @param gamePanel The game panel container for animations
     * @param displayMatrix 2D array of Rectangle objects representing the display
     * @param hiddenRows Number of rows hidden at top (for offset calculation)
     * @param onComplete Callback executed when animation completes
     */
    public void playAppropriateAnimation(Pane gamePanel, Rectangle[][] displayMatrix, int hiddenRows, Runnable onComplete) {
        if (clearedRows.isEmpty()) {
            if (onComplete != null) onComplete.run();
            return;
        }

        switch (linesRemoved) {
            case 1:
                animateLineClear(gamePanel, displayMatrix, hiddenRows, onComplete);
                break;
            case 2:
                animateLineClearCascade(gamePanel, displayMatrix, hiddenRows, onComplete);
                break;
            case 3:
            case 4:
                animateLineClearFlash(gamePanel, displayMatrix, hiddenRows, onComplete);
                break;
            default:
                animateLineClear(gamePanel, displayMatrix, hiddenRows, onComplete);
        }
    }

    /**
     * Animates row clears with a simple fade-out effect.
     * Creates a subtle, smooth disappearance of cleared rows.
     *
     * @param gamePanel The game panel container for animations
     * @param displayMatrix 2D array of Rectangle objects representing the display
     * @param hiddenRows Number of rows hidden at top (for offset calculation)
     * @param onComplete Callback executed when animation completes
     */
    public void animateSimpleFade(Pane gamePanel, Rectangle[][] displayMatrix, int hiddenRows, Runnable onComplete) {
        if (displayMatrix == null || displayMatrix.length == 0 || clearedRows.isEmpty()) {
            if (onComplete != null) onComplete.run();
            return;
        }

        List<FadeTransition> fadeTransitions = new ArrayList<>();

        for (int row : clearedRows) {
            int visualRow = row;
            if (visualRow < 0 || visualRow >= displayMatrix.length) continue;

            for (Rectangle rect : displayMatrix[visualRow]) {
                if (rect == null || rect.getFill() == Color.TRANSPARENT) continue;

                FadeTransition fade = new FadeTransition(Duration.millis(300), rect);
                fade.setFromValue(1.0);
                fade.setToValue(0.0);
                fadeTransitions.add(fade);
            }
        }

        if (!fadeTransitions.isEmpty()) {
            ParallelTransition fadeAnimation = new ParallelTransition();
            fadeAnimation.getChildren().addAll(fadeTransitions);
            fadeAnimation.setOnFinished(e -> {
                if (onComplete != null) onComplete.run();
            });
            fadeAnimation.play();
        } else {
            if (onComplete != null) onComplete.run();
        }
    }

    /**
     * Creates scale and fade animations for all rectangles in a row.
     *
     * @param rowRectangles Array of Rectangle objects in the row to animate
     * @return List of Transition animations for the row
     */
    private List<Transition> createRowClearAnimations(Rectangle[] rowRectangles) {
        List<Transition> transitions = new ArrayList<>();

        for (Rectangle rect : rowRectangles) {
            if (rect == null || rect.getFill() == Color.TRANSPARENT) continue;

            ScaleTransition scaleTransition = new ScaleTransition(Duration.millis(200), rect);
            scaleTransition.setToX(0.01);
            scaleTransition.setToY(0.01);

            FadeTransition fadeTransition = new FadeTransition(Duration.millis(200), rect);
            fadeTransition.setToValue(0);

            ParallelTransition cellAnimation = new ParallelTransition(scaleTransition, fadeTransition);
            transitions.add(cellAnimation);
        }

        return transitions;
    }

    /**
     * Creates a deep copy of a 2D integer matrix.
     *
     * @param matrix The matrix to copy
     * @return New copy of the matrix, or null if input is null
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
     * Checks if a ClearRow object indicates any rows were cleared.
     *
     * @param clearRow The ClearRow object to check (may be null)
     * @return true if clearRow is non-null and has cleared rows, false otherwise
     */
    public static boolean hasClearedRows(ClearRow clearRow) {
        return clearRow != null && clearRow.getLinesRemoved() > 0;
    }

    /**
     * Gets the number of cleared rows from a ClearRow object.
     *
     * @param clearRow The ClearRow object to check (may be null)
     * @return Number of cleared rows, or 0 if clearRow is null
     */
    public static int getClearedRowCount(ClearRow clearRow) {
        return clearRow != null ? clearRow.getLinesRemoved() : 0;
    }
}