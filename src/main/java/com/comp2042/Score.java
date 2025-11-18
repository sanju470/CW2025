package com.comp2042;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;

public final class Score {

    private final IntegerProperty score = new SimpleIntegerProperty(0);

    public IntegerProperty scoreProperty() {
        return score;
    }

    /**
     * Add normal score (line clear, soft drop, etc.)
     */
    public void add(int value) {
        score.set(score.get() + value);
    }

    /**
     * Add BONUS points (power-ups, combos, streaks)
     */
    public void addBonus(int bonus) {
        score.set(score.get() + bonus);
    }

    /**
     * Reset score to zero
     */
    public void reset() {
        score.set(0);
    }

    /**
     * Get current score as an int
     */
    public int get() {
        return score.get();
    }
}
