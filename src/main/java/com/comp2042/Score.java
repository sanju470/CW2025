package com.comp2042;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import java.util.List;

/**
 * Score system for Tetris.
 *
 * Features:
 *  - JavaFX property bindings
 *  - Classic NES Tetris scoring rules
 *  - Automatic line → level progression
 *  - Level is clamped between 1 and MAX_LEVEL
 *  - Supports hard/soft drop scoring
 *  - Provides drop delay per level for Timeline speed adjustment
 *  - Complete line clearing logic with animations
 */
public final class Score {

    // Classic NES Tetris scoring constants
    private static final int SINGLE = 40;
    private static final int DOUBLE = 100;
    private static final int TRIPLE = 300;
    private static final int TETRIS = 1200;

    // Level cap
    private static final int MAX_LEVEL = 15;

    // JavaFX bound properties
    private final IntegerProperty score = new SimpleIntegerProperty(0);
    private final IntegerProperty level = new SimpleIntegerProperty(1);
    private final IntegerProperty lines = new SimpleIntegerProperty(0);

    // Line clearing state
    private List<Integer> lastClearedRows;
    private boolean wasTetris = false;

    // -----------------------------------------------------------
    // Property accessors
    // -----------------------------------------------------------
    public IntegerProperty scoreProperty() { return score; }
    public IntegerProperty levelProperty() { return level; }
    public IntegerProperty linesProperty() { return lines; }

    public int getScore() { return score.get(); }
    public int getLevel() { return level.get(); }
    public int getLines() { return lines.get(); }

    // -----------------------------------------------------------
    // Reset
    // -----------------------------------------------------------
    /** Resets score, level, and lines for a new game. */
    public void reset() {
        score.set(0);
        level.set(1);
        lines.set(0);
        lastClearedRows = null;
        wasTetris = false;
    }

    // -----------------------------------------------------------
    // Generic score increment
    // -----------------------------------------------------------
    /** Adds a generic score amount. */
    public void add(int value) {
        if (value > 0) score.set(score.get() + value);
    }

    /** Award soft-drop score (1 point per tile). */
    public void addSoftDrop(int steps) {
        if (steps > 0) score.set(score.get() + steps);
    }

    /** Award hard-drop score (2 points per tile). */
    public void addHardDrop(int steps) {
        if (steps > 0) score.set(score.get() + steps * 2);
    }

    /** Award a generic bonus (combos, back-to-back, power-ups). */
    public void addBonus(int bonus) {
        if (bonus > 0) score.set(score.get() + bonus);
    }

    // -----------------------------------------------------------
    // Line clear scoring - COMPLETE LOGIC
    // -----------------------------------------------------------
    /**
     * Applies NES Tetris scoring rules for clearing 1-4 lines.
     * Includes back-to-back Tetris bonus logic.
     */
    public void addLines(int cleared) {
        if (cleared <= 0) return;

        // Increment total lines
        lines.set(lines.get() + cleared);

        // Determine base score
        int baseScore = switch (cleared) {
            case 1 -> SINGLE;
            case 2 -> DOUBLE;
            case 3 -> TRIPLE;
            case 4 -> TETRIS;
            default -> 0;
        };

        // Apply level multiplier
        int gained = baseScore * level.get();

        // Back-to-back Tetris bonus (50% increase)
        if (cleared == 4 && wasTetris) {
            gained += gained / 2; // 50% bonus
        }

        // Update Tetris state for next calculation
        wasTetris = (cleared == 4);

        score.set(score.get() + gained);
        updateLevel();
    }

    /**
     * Process line clears with row information for animations
     */
    public void processLineClears(List<Integer> clearedRows, int[][] boardMatrix) {
        if (clearedRows == null || clearedRows.isEmpty()) return;

        lastClearedRows = clearedRows;
        addLines(clearedRows.size());

        // Additional bonus for multiple line clears in succession
        if (clearedRows.size() >= 3) {
            addBonus(clearedRows.size() * 50 * level.get());
        }
    }

    /**
     * Get the last cleared rows for animation purposes
     */
    public List<Integer> getLastClearedRows() {
        return lastClearedRows;
    }

    // -----------------------------------------------------------
    // Level logic
    // -----------------------------------------------------------
    /** Updates level based on lines cleared (10 lines per level). */
    private void updateLevel() {
        int newLevel = (lines.get() / 10) + 1;

        // Clamp between 1 and MAX_LEVEL
        if (newLevel > MAX_LEVEL) newLevel = MAX_LEVEL;
        if (newLevel < 1) newLevel = 1;

        level.set(newLevel);
    }

    // -----------------------------------------------------------
    // Drop speed for Timeline
    // -----------------------------------------------------------
    /**
     * Returns drop delay in milliseconds based on current level.
     * Higher levels → faster drop.
     * Uses classic NES Tetris gravity formula.
     */
    public long getDropDelayMillis() {
        // NES Tetris gravity: frames per grid cell
        int[] nesFrames = {
                48, 43, 38, 33, 28, 23, 18, 13, 8, 6,
                5, 5, 5, 4, 4, 4, 3, 3, 3, 2,
                2, 2, 2, 2, 2, 2, 2, 2, 2, 1
        };

        int levelIndex = Math.min(level.get() - 1, nesFrames.length - 1);
        int frames = nesFrames[levelIndex];

        // Convert frames to milliseconds (assuming 60 FPS)
        return (long) (frames * (1000.0 / 60.0));
    }

    /**
     * Alternative simplified drop delay for easier tuning
     */
    public long getSimpleDropDelayMillis() {
        // Level 1 = 800ms, decreasing to 100ms at level 15
        return Math.max(100, 800 - (level.get() - 1) * 50);
    }

    // -----------------------------------------------------------
    // Game state queries
    // -----------------------------------------------------------
    /** Check if player has reached maximum level */
    public boolean isMaxLevel() {
        return level.get() >= MAX_LEVEL;
    }

    /** Get progress to next level (0.0 to 1.0) */
    public double getLevelProgress() {
        int linesInLevel = lines.get() % 10;
        return linesInLevel / 10.0;
    }

    /** Get lines needed for next level */
    public int getLinesToNextLevel() {
        return 10 - (lines.get() % 10);
    }

    // -----------------------------------------------------------
    // Statistics
    // -----------------------------------------------------------
    /** Calculate lines per minute (LPM) based on game duration */
    public double calculateLPM(long gameDurationMillis) {
        if (gameDurationMillis <= 0) return 0.0;
        double minutes = gameDurationMillis / 60000.0;
        return lines.get() / minutes;
    }

    /** Calculate score per minute (SPM) based on game duration */
    public double calculateSPM(long gameDurationMillis) {
        if (gameDurationMillis <= 0) return 0.0;
        double minutes = gameDurationMillis / 60000.0;
        return score.get() / minutes;
    }
}