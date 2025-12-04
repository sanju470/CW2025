package com.comp2042;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import java.util.List;

/**
 * Handles the scoring, level progression, and line-clearing logic
 * for a Tetris game implementation.
 *
 * <p>Features:</p>
 * <ul>
 *     <li>Full JavaFX property bindings for score, level, and lines</li>
 *     <li>Implements classic NES Tetris scoring values</li>
 *     <li>Automatic level progression (10 lines per level)</li>
 *     <li>Back-to-back Tetris bonus scoring</li>
 *     <li>Soft-drop and hard-drop scoring</li>
 *     <li>Drop delay formulas (NES gravity and simplified model)</li>
 *     <li>Stores last cleared rows for visual animations</li>
 *     <li>Supports combo or multi-clear bonuses</li>
 * </ul>
 */
public final class Score {

    // -------------------------------------------------------------------------
    // Scoring constants (NES Tetris rules)
    // -------------------------------------------------------------------------

    /** Score for clearing a single line. */
    private static final int SINGLE = 40;

    /** Score for clearing two lines. */
    private static final int DOUBLE = 100;

    /** Score for clearing three lines. */
    private static final int TRIPLE = 300;

    /** Score for clearing four lines (Tetris). */
    private static final int TETRIS = 1200;

    /** Maximum level that can be reached. */
    private static final int MAX_LEVEL = 15;

    // -------------------------------------------------------------------------
    // Properties
    // -------------------------------------------------------------------------

    /** Total accumulated score. */
    private final IntegerProperty score = new SimpleIntegerProperty(0);

    /** Current level of the player. */
    private final IntegerProperty level = new SimpleIntegerProperty(1);

    /** Total number of cleared lines. */
    private final IntegerProperty lines = new SimpleIntegerProperty(0);

    // -------------------------------------------------------------------------
    // State tracking
    // -------------------------------------------------------------------------

    /** Stores the indexes of the most recently cleared rows for animations. */
    private List<Integer> lastClearedRows;

    /** Whether the previous clear was a Tetris (for back-to-back logic). */
    private boolean wasTetris = false;

    // -------------------------------------------------------------------------
    // Property accessors
    // -------------------------------------------------------------------------

    /**
     * @return JavaFX property representing the current score
     */
    public IntegerProperty scoreProperty() { return score; }

    /**
     * @return JavaFX property representing the current level
     */
    public IntegerProperty levelProperty() { return level; }

    /**
     * @return JavaFX property representing total cleared lines
     */
    public IntegerProperty linesProperty() { return lines; }

    /**
     * @return numeric score value
     */
    public int getScore() { return score.get(); }

    /**
     * @return numeric level value
     */
    public int getLevel() { return level.get(); }

    /**
     * @return numeric total lines cleared
     */
    public int getLines() { return lines.get(); }

    // -------------------------------------------------------------------------
    // Reset
    // -------------------------------------------------------------------------

    /**
     * Resets score, level, lines, and internal tracking for a new game.
     */
    public void reset() {
        score.set(0);
        level.set(1);
        lines.set(0);
        lastClearedRows = null;
        wasTetris = false;
    }

    // -------------------------------------------------------------------------
    // Generic scoring
    // -------------------------------------------------------------------------

    /**
     * Adds a flat score value to the total score.
     *
     * @param value score to add (must be positive)
     */
    public void add(int value) {
        if (value > 0) score.set(score.get() + value);
    }

    /**
     * Awards points for soft dropping.
     * NES standard: 1 point per tile moved down manually.
     *
     * @param steps number of downward steps
     */
    public void addSoftDrop(int steps) {
        if (steps > 0) score.set(score.get() + steps);
    }

    /**
     * Awards points for hard dropping.
     * NES standard: 2 points per tile instantly dropped.
     *
     * @param steps number of tiles moved by hard drop
     */
    public void addHardDrop(int steps) {
        if (steps > 0) score.set(score.get() + steps * 2);
    }

    /**
     * Adds a bonus score (combos, back-to-back, power-ups).
     *
     * @param bonus bonus amount
     */
    public void addBonus(int bonus) {
        if (bonus > 0) score.set(score.get() + bonus);
    }

    // -------------------------------------------------------------------------
    // Line clearing (scoring + level updates)
    // -------------------------------------------------------------------------

    /**
     * Applies NES Tetris scoring rules based on how many lines were cleared.
     *
     * <p>Scoring formula:</p>
     * <pre>
     * single = 40 × level
     * double = 100 × level
     * triple = 300 × level
     * tetris = 1200 × level
     *
     * Back-to-back Tetris: +50% score bonus.
     * </pre>
     *
     * @param cleared number of lines cleared (1–4)
     */
    public void addLines(int cleared) {
        if (cleared <= 0) return;

        lines.set(lines.get() + cleared);

        int baseScore = switch (cleared) {
            case 1 -> SINGLE;
            case 2 -> DOUBLE;
            case 3 -> TRIPLE;
            case 4 -> TETRIS;
            default -> 0;
        };

        int gained = baseScore * level.get();

        // Bonus for consecutive Tetrises
        if (cleared == 4 && wasTetris) {
            gained += gained / 2; // +50%
        }

        wasTetris = (cleared == 4);

        score.set(score.get() + gained);
        updateLevel();
    }

    /**
     * Handles full line-clearing state, including:
     * <ul>
     *     <li>Storing cleared row indexes</li>
     *     <li>Applying scoring</li>
     *     <li>Combo/multi-clear bonus scoring</li>
     * </ul>
     *
     * @param clearedRows list of cleared row indexes
     * @param boardMatrix board matrix (optional, for animation or logic)
     */
    public void processLineClears(List<Integer> clearedRows, int[][] boardMatrix) {
        if (clearedRows == null || clearedRows.isEmpty()) return;

        lastClearedRows = clearedRows;
        addLines(clearedRows.size());

        // Multi-line clear bonus (≥3 lines)
        if (clearedRows.size() >= 3) {
            addBonus(clearedRows.size() * 50 * level.get());
        }
    }

    /**
     * @return list of the last cleared row indexes (for animations)
     */
    public List<Integer> getLastClearedRows() {
        return lastClearedRows;
    }

    // -------------------------------------------------------------------------
    // Level logic
    // -------------------------------------------------------------------------

    /**
     * Updates the player's level.
     * <p>10 lines → +1 level.</p>
     * Ensures level remains within range [1, MAX_LEVEL].
     */
    private void updateLevel() {
        int newLevel = (lines.get() / 10) + 1;

        if (newLevel > MAX_LEVEL) newLevel = MAX_LEVEL;
        if (newLevel < 1) newLevel = 1;

        level.set(newLevel);
    }

    // -------------------------------------------------------------------------
    // Drop speed calculations
    // -------------------------------------------------------------------------

    /**
     * Returns drop delay in milliseconds based on NES gravity tables.
     *
     * @return milliseconds between automatic downward movement
     */
    public long getDropDelayMillis() {
        int[] nesFrames = {
                48, 43, 38, 33, 28, 23, 18, 13, 8, 6,
                5, 5, 5, 4, 4, 4, 3, 3, 3, 2,
                2, 2, 2, 2, 2, 2, 2, 2, 2, 1
        };

        int levelIndex = Math.min(level.get() - 1, nesFrames.length - 1);
        int frames = nesFrames[levelIndex];

        return (long) (frames * (1000.0 / 60.0)); // 60 FPS → ms
    }

    /**
     * A simplified drop-speed model that is easier to tweak.
     *
     * @return ms delay between automatic drops
     */
    public long getSimpleDropDelayMillis() {
        return Math.max(100, 800 - (level.get() - 1) * 50);
    }

    // -------------------------------------------------------------------------
    // Progress / statistics
    // -------------------------------------------------------------------------

    /**
     * @return true if the player has reached the maximum level
     */
    public boolean isMaxLevel() {
        return level.get() >= MAX_LEVEL;
    }

    /**
     * Returns progress toward the next level.
     *
     * @return value from 0.0 to 1.0
     */
    public double getLevelProgress() {
        int linesInLevel = lines.get() % 10;
        return linesInLevel / 10.0;
    }

    /**
     * @return number of lines needed to reach the next level
     */
    public int getLinesToNextLevel() {
        return 10 - (lines.get() % 10);
    }

    /**
     * Computes Lines Per Minute (LPM).
     *
     * @param gameDurationMillis total game duration in ms
     * @return lines per minute
     */
    public double calculateLPM(long gameDurationMillis) {
        if (gameDurationMillis <= 0) return 0.0;
        double minutes = gameDurationMillis / 60000.0;
        return lines.get() / minutes;
    }

    /**
     * Computes Score Per Minute (SPM).
     *
     * @param gameDurationMillis total game duration in ms
     * @return score per minute
     */
    public double calculateSPM(long gameDurationMillis) {
        if (gameDurationMillis <= 0) return 0.0;
        double minutes = gameDurationMillis / 60000.0;
        return score.get() / minutes;
    }
}
