package com.comp2042;

import javafx.animation.*;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Represents the result of clearing rows on a Tetris-like game board.
 * This class encapsulates information about completed rows, including
 * the number of lines cleared, the updated board matrix, score bonus,
 * and the specific rows that were cleared.
 *
 * <p>The class provides multiple animation strategies for visualizing
 * row clears with callback support for synchronization with game logic.
 * All row indices use VISUAL coordinates (0-19 rows).</p>
 *
 * <p><strong>Thread Safety Note:</strong> This class is immutable and
 * thread-safe for all getter methods. Animation methods should be
 * called on the JavaFX Application Thread.</p>
 */
public final class ClearRow {

    private final int linesRemoved;
    private final int[][] newMatrix;
    private final int scoreBonus;
    private final List<Integer> clearedRows;

    /**
     * Constructs a new ClearRow object with the specified row clear information.
     *
     * @param linesRemoved Number of rows that were cleared (0-4)
     * @param newMatrix The updated board matrix after rows are cleared and shifted down.
     *                  Must not be null.
     * @param scoreBonus Bonus points awarded for clearing these lines.
     * @param clearedRows List of cleared row indices from top to bottom (0-based,
     *                    using visual coordinates).
     *                    Must not be null.
     * @throws NullPointerException if {@code newMatrix} or {@code clearedRows} is null
     */
    public ClearRow(int linesRemoved, int[][] newMatrix, int scoreBonus, List<Integer> clearedRows) {
        this.linesRemoved = linesRemoved;
        this.newMatrix = copyMatrix(newMatrix); // deep copy for immutability
        this.scoreBonus = scoreBonus;
        this.clearedRows = new ArrayList<>(clearedRows); // defensive copy
    }

    /**
     * Returns the number of rows that were cleared.
     *
     * @return the number of cleared rows (0-4)
     */
    public int getLinesRemoved() {
        return linesRemoved;
    }

    /**
     * Returns a deep copy of the updated board matrix after row clearing.
     * The matrix represents the board state with cleared rows removed and
     * remaining rows shifted down appropriately.
     *
     * @return a deep copy of the new board matrix
     */
    public int[][] getNewMatrix() {
        return copyMatrix(newMatrix); // Return defensive copy
    }

    /**
     * Returns the score bonus awarded for clearing these rows.
     * The bonus typically depends on the number of lines cleared (single, double,
     * triple, or Tetris).
     *
     * @return the score bonus points
     */
    public int getScoreBonus() {
        return scoreBonus;
    }

    /**
     * Returns a copy of the list of cleared row indices.
     * Row indices are in visual coordinates (0-19, where 0 is the top visible row).
     * The list is ordered from top to bottom.
     *
     * @return a new list containing the cleared row indices
     */
    public List<Integer> getClearedRows() {
        return new ArrayList<>(clearedRows); // Return defensive copy
    }

    // ============================
    // Enhanced Animation Logic with Callbacks
    // ============================

    /**
     * Animates the clearing of lines with a simple simultaneous animation.
     * All cleared rows animate at the same time.
     *
     * <p><strong>Animation:</strong> Each cell in cleared rows scales down and fades out.</p>
     * <p><strong>Thread Requirement:</strong> Must be called on JavaFX Application Thread.</p>
     *
     * @param gamePanel The game panel where animation occurs. If null, animation is skipped.
     * @param displayMatrix The 2D array of Rectangle objects representing the visual board.
     *                      Must be non-null and properly sized.
     * @param hiddenRows Number of hidden rows at the top of the board (used for coordinate conversion).
     * @param onComplete Callback to execute after animation completes. May be null.
     */
    public void animateLineClear(Pane gamePanel, Rectangle[][] displayMatrix, int hiddenRows, Runnable onComplete) {
        if (displayMatrix == null || displayMatrix.length == 0 || clearedRows.isEmpty()) {
            if (onComplete != null) onComplete.run();
            return;
        }

        List<Transition> allTransitions = new ArrayList<>();

        for (int row : clearedRows) {
            int visualRow = row; // Uses visual coordinates directly
            if (visualRow < 0 || visualRow >= displayMatrix.length) continue;

            List<Transition> rowTransitions = createRowClearAnimations(displayMatrix[visualRow]);
            allTransitions.addAll(rowTransitions);
        }

        if (!allTransitions.isEmpty()) {
            ParallelTransition clearAnimation = new ParallelTransition();
            clearAnimation.getChildren().addAll(allTransitions);

            // Add callback when animation completes
            clearAnimation.setOnFinished(e -> {
                if (onComplete != null) onComplete.run();
            });

            clearAnimation.play();
        } else {
            if (onComplete != null) onComplete.run();
        }
    }

    /**
     * Animates line clears with a cascading effect from top to bottom.
     * Each row clears slightly after the one above it.
     *
     * <p><strong>Animation:</strong> Rows clear in sequence with a small delay between each.</p>
     * <p><strong>Thread Requirement:</strong> Must be called on JavaFX Application Thread.</p>
     *
     * @param gamePanel The game panel where animation occurs. If null, animation is skipped.
     * @param displayMatrix The 2D array of Rectangle objects representing the visual board.
     * @param hiddenRows Number of hidden rows at the top of the board.
     * @param onComplete Callback to execute after all animations complete. May be null.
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
     * Animates line clears with a flash effect, typically used for Tetris (4 lines).
     *
     * <p><strong>Animation:</strong> Rows flash white, then return to original color,
     * then fade out.</p>
     * <p><strong>Thread Requirement:</strong> Must be called on JavaFX Application Thread.</p>
     *
     * @param gamePanel The game panel where animation occurs. If null, animation is skipped.
     * @param displayMatrix The 2D array of Rectangle objects representing the visual board.
     * @param hiddenRows Number of hidden rows at the top of the board.
     * @param onComplete Callback to execute after animation completes. May be null.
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
     * Plays an appropriate animation based on the number of lines cleared.
     * Different animations are used for different numbers of cleared lines:
     * <ul>
     *   <li>1 line: Simple simultaneous animation</li>
     *   <li>2 lines: Cascading animation</li>
     *   <li>3-4 lines: Flash animation (Tetris effect)</li>
     * </ul>
     *
     * @param gamePanel The game panel where animation occurs.
     * @param displayMatrix The 2D array of Rectangle objects representing the visual board.
     * @param hiddenRows Number of hidden rows at the top of the board.
     * @param onComplete Callback to execute after animation completes.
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
            case 4: // Tetris!
                animateLineClearFlash(gamePanel, displayMatrix, hiddenRows, onComplete);
                break;
            default:
                animateLineClear(gamePanel, displayMatrix, hiddenRows, onComplete);
        }
    }

    /**
     * Animates line clears with a simple fade-out effect.
     * This is a simpler alternative to the other animation methods.
     *
     * @param gamePanel The game panel where animation occurs.
     * @param displayMatrix The 2D array of Rectangle objects representing the visual board.
     * @param hiddenRows Number of hidden rows at the top of the board.
     * @param onComplete Callback to execute after animation completes.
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
     * Creates animation transitions for clearing a single row of rectangles.
     *
     * @param rowRectangles Array of Rectangle objects representing a single row.
     *                      May contain null or transparent rectangles.
     * @return List of Transition objects for animating the row clear.
     *         Returns an empty list if no valid rectangles are found.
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
     * Utility method to create a deep copy of a 2D integer array.
     *
     * @param matrix The matrix to copy. May be null.
     * @return A deep copy of the matrix, or null if the input was null.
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
     * Static utility method to check if a ClearRow object contains cleared rows.
     *
     * @param clearRow The ClearRow object to check. May be null.
     * @return {@code true} if clearRow is not null and has cleared rows,
     *         {@code false} otherwise.
     */
    public static boolean hasClearedRows(ClearRow clearRow) {
        return clearRow != null && clearRow.getLinesRemoved() > 0;
    }

    /**
     * Static utility method to get the number of cleared rows from a ClearRow object.
     *
     * @param clearRow The ClearRow object to check. May be null.
     * @return The number of cleared rows, or 0 if clearRow is null.
     */
    public static int getClearedRowCount(ClearRow clearRow) {
        return clearRow != null ? clearRow.getLinesRemoved() : 0;
    }
}