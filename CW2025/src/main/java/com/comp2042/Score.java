package com.comp2042;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import java.util.List;

/**
 * Score management class for Tetris game.
 * Tracks score, level, and lines cleared with JavaFX observable properties.
 * Handles scoring calculations and level progression.
 *
 * @author Sanjivan
 * @version 1.0
 */
public final class Score {

    // Standard Tetris scoring constants (based on original NES scoring)
    private static final int SINGLE = 40;
    private static final int DOUBLE = 100;
    private static final int TRIPLE = 300;
    private static final int TETRIS = 1200;
    private static final int MAX_LEVEL = 15;

    // Observable properties for UI binding
    private final IntegerProperty score = new SimpleIntegerProperty(0);
    private final IntegerProperty level = new SimpleIntegerProperty(1);
    private final IntegerProperty lines = new SimpleIntegerProperty(0);

    private List<Integer> lastClearedRows;
    private boolean wasTetris = false;

    /**
     * Constructs a new Score object with initial values set to zero.
     */
    public Score() {
        // Constructor intentionally left empty as initialization is done in field declarations
    }

    /**
     * Gets the observable score property for UI binding.
     * @return Observable score property for UI binding
     */
    public IntegerProperty scoreProperty() { return score; }

    /**
     * Gets the observable level property for UI binding.
     * @return Observable level property for UI binding
     */
    public IntegerProperty levelProperty() { return level; }

    /**
     * Gets the observable lines property for UI binding.
     * @return Observable lines property for UI binding
     */
    public IntegerProperty linesProperty() { return lines; }

    /**
     * Gets the current score value.
     * @return Current score value
     */
    public int getScore() { return score.get(); }

    /**
     * Gets the current level (1-based).
     * @return Current level (1-based)
     */
    public int getLevel() { return level.get(); }

    /**
     * Gets the total lines cleared.
     * @return Total lines cleared
     */
    public int getLines() { return lines.get(); }

    /**
     * Resets all scoring data to initial state.
     * Called when starting a new game.
     */
    public void reset() {
        score.set(0);
        level.set(1);
        lines.set(0);
        lastClearedRows = null;
        wasTetris = false;
    }

    /**
     * Adds arbitrary points to the score.
     *
     * @param value Points to add (must be positive)
     */
    public void add(int value) {
        if (value > 0) score.set(score.get() + value);
    }

    /**
     * Adds points for soft dropping (manual downward movement).
     * Typically 1 point per cell moved down.
     *
     * @param steps Number of cells moved down
     */
    public void addSoftDrop(int steps) {
        if (steps > 0) score.set(score.get() + steps);
    }

    /**
     * Adds points for hard dropping (instant placement).
     * Typically 2 points per cell skipped.
     *
     * @param steps Number of cells skipped in hard drop
     */
    public void addHardDrop(int steps) {
        if (steps > 0) score.set(score.get() + steps * 2);
    }

    /**
     * Adds bonus points (for power-ups, special moves, etc.).
     *
     * @param bonus Bonus points to add
     */
    public void addBonus(int bonus) {
        if (bonus > 0) score.set(score.get() + bonus);
    }

    /**
     * Adds points for cleared lines using standard Tetris scoring formula.
     * Formula: Base points × Current Level
     * Tetris bonus: 50% extra for consecutive Tetris clears.
     *
     * @param cleared Number of lines cleared simultaneously (1-4)
     */
    public void addLines(int cleared) {
        if (cleared <= 0) return;

        // Update total lines count
        lines.set(lines.get() + cleared);

        // Determine base score based on number of lines
        int baseScore = switch (cleared) {
            case 1 -> SINGLE;      // Single: 40 points
            case 2 -> DOUBLE;      // Double: 100 points
            case 3 -> TRIPLE;      // Triple: 300 points
            case 4 -> TETRIS;      // Tetris: 1200 points
            default -> 0;
        };

        // Multiply by current level
        int gained = baseScore * level.get();

        // Tetris bonus: 50% extra for back-to-back Tetris clears
        if (cleared == 4 && wasTetris) {
            gained += gained / 2;
        }

        // Track for next Tetris bonus
        wasTetris = (cleared == 4);
        score.set(score.get() + gained);
        updateLevel();
    }

    /**
     * Processes line clears with additional information for potential bonuses.
     *
     * @param clearedRows List of row indices that were cleared
     * @param boardMatrix The board state after clearing (for potential analysis)
     */
    public void processLineClears(List<Integer> clearedRows, int[][] boardMatrix) {
        if (clearedRows == null || clearedRows.isEmpty()) return;

        lastClearedRows = clearedRows;
        addLines(clearedRows.size());

        // Bonus for clearing 3+ lines simultaneously
        if (clearedRows.size() >= 3) {
            addBonus(clearedRows.size() * 50 * level.get());
        }
    }

    /**
     * Gets the row indices from the last line clear operation.
     * Useful for animations or visual effects.
     *
     * @return List of cleared row indices, or null if no recent clears
     */
    public List<Integer> getLastClearedRows() {
        return lastClearedRows;
    }

    /**
     * Updates level based on total lines cleared.
     * Standard progression: Level increases every 10 lines.
     * Maximum level is capped at MAX_LEVEL (15).
     */
    private void updateLevel() {
        int newLevel = (lines.get() / 10) + 1;

        if (newLevel > MAX_LEVEL) newLevel = MAX_LEVEL;
        if (newLevel < 1) newLevel = 1;

        level.set(newLevel);
    }

    /**
     * Gets the drop delay in milliseconds based on current level.
     * Uses original NES Tetris frame timings for authentic gameplay.
     *
     * @return Drop delay in milliseconds
     */
    public long getDropDelayMillis() {
        // NES Tetris frame delays for gravity (frames per cell drop)
        int[] nesFrames = {
                48, 43, 38, 33, 28, 23, 18, 13, 8, 6,   // Levels 1-10
                5, 5, 5, 4, 4, 4, 3, 3, 3, 2,           // Levels 11-20
                2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1         // Levels 21-30
        };

        int levelIndex = Math.min(level.get() - 1, nesFrames.length - 1);
        int frames = nesFrames[levelIndex];

        // Convert frames to milliseconds (NES runs at 60 FPS)
        return (long) (frames * (1000.0 / 60.0));
    }

    /**
     * Gets a simplified drop delay for easier gameplay.
     * Decreases by 50ms per level, with minimum of 100ms.
     *
     * @return Drop delay in milliseconds
     */
    public long getSimpleDropDelayMillis() {
        return Math.max(100, 800 - (level.get() - 1) * 50);
    }

    /**
     * Checks if maximum level has been reached.
     *
     * @return true if current level is MAX_LEVEL or higher, false otherwise
     */
    public boolean isMaxLevel() {
        return level.get() >= MAX_LEVEL;
    }

    /**
     * Calculates progress towards next level as a percentage.
     *
     * @return Progress percentage (0.0 to 1.0)
     */
    public double getLevelProgress() {
        int linesInLevel = lines.get() % 10;
        return linesInLevel / 10.0;
    }

    /**
     * Gets number of lines needed to reach next level.
     *
     * @return Lines remaining until level up (1-10)
     */
    public int getLinesToNextLevel() {
        return 10 - (lines.get() % 10);
    }

    /**
     * Calculates lines per minute (LPM) performance metric.
     *
     * @param gameDurationMillis Total game time in milliseconds
     * @return Lines per minute, or 0.0 if duration is invalid
     */
    public double calculateLPM(long gameDurationMillis) {
        if (gameDurationMillis <= 0) return 0.0;
        double minutes = gameDurationMillis / 60000.0;
        return lines.get() / minutes;
    }

    /**
     * Calculates score per minute (SPM) performance metric.
     *
     * @param gameDurationMillis Total game time in milliseconds
     * @return Score per minute, or 0.0 if duration is invalid
     */
    public double calculateSPM(long gameDurationMillis) {
        if (gameDurationMillis <= 0) return 0.0;
        double minutes = gameDurationMillis / 60000.0;
        return score.get() / minutes;
    }
}