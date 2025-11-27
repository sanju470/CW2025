package com.comp2042;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;

/**
 * Score handler for the Tetris game.
 * Tracks current score, level, lines cleared, and handles bonuses.
 */
public final class Score {

    private final IntegerProperty score = new SimpleIntegerProperty(0);
    private final IntegerProperty level = new SimpleIntegerProperty(1);
    private final IntegerProperty lines = new SimpleIntegerProperty(0);

    /** ---------------------------
     * Properties for JavaFX binding
     * --------------------------- */
    public IntegerProperty scoreProperty() {
        return score;
    }

    public IntegerProperty levelProperty() {
        return level;
    }

    public IntegerProperty linesProperty() {
        return lines;
    }

    /** ---------------------------
     * Add normal points (line clear, soft drop, etc.)
     * --------------------------- */
    public void add(int value) {
        if (value > 0) {
            score.set(score.get() + value);
        }
    }

    /** ---------------------------
     * Add BONUS points (power-ups, combos, streaks)
     * --------------------------- */
    public void addBonus(int bonus) {
        if (bonus > 0) {
            score.set(score.get() + bonus);
        }
    }

    /** ---------------------------
     * Reset score, level, and lines
     * --------------------------- */
    public void reset() {
        score.set(0);
        level.set(1);
        lines.set(0);
    }

    /** ---------------------------
     * Increment lines cleared
     * Automatically increases level every 10 lines
     * --------------------------- */
    public void addLines(int cleared) {
        if (cleared > 0) {
            lines.set(lines.get() + cleared);
            level.set(1 + (lines.get() / 10)); // every 10 lines increase level
        }
    }

    /** ---------------------------
     * Getters
     * --------------------------- */
    public int getScore() {
        return score.get();
    }

    public int getLevel() {
        return level.get();
    }

    public int getLines() {
        return lines.get();
    }
}
