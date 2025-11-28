package com.comp2042;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;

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
 */
public final class Score {

    // Classic NES Tetris scoring constants
    private static final int SINGLE = 40;
    private static final int DOUBLE = 100;
    private static final int TRIPLE = 300;
    private static final int TETRIS = 1200;

    // Level cap
    private static final int MAX_LEVEL = 10;

    // JavaFX bound properties
    private final IntegerProperty score = new SimpleIntegerProperty(0);
    private final IntegerProperty level = new SimpleIntegerProperty(1);
    private final IntegerProperty lines = new SimpleIntegerProperty(0);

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
    // Line clear scoring
    // -----------------------------------------------------------
    /** Applies NES Tetris scoring rules for clearing 1-4 lines. */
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
        score.set(score.get() + gained);

        updateLevel();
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
     */
    public long getDropDelayMillis() {
        // Example: Level 1 = 400ms, decrease by 30ms per level, minimum 100ms
        return Math.max(100, 400 - (level.get() - 1) * 30);
    }
}
