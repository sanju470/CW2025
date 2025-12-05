package com.comp2042;

/**
 * Enumeration representing different types of game events that can occur.
 * Used for event handling, game state updates, and triggering animations/sounds.
 */
public enum EventType {

    /**
     * Brick moved down by one cell (either user or automatic).
     * Triggered by down arrow key or game timer.
     */
    DOWN,

    /**
     * Brick moved left by one cell.
     * Triggered by left arrow key.
     */
    LEFT,

    /**
     * Brick moved right by one cell.
     * Triggered by right arrow key.
     */
    RIGHT,

    /**
     * Brick rotated clockwise.
     * Generic rotation event (may be superseded by ROTATE_LEFT/ROTATE_RIGHT).
     */
    ROTATE,

    /**
     * Brick rotated counter-clockwise.
     * Alternative rotation direction (often mapped to 'Z' key).
     */
    ROTATE_LEFT,

    /**
     * Brick rotated clockwise.
     * Alternative rotation direction (often mapped to 'X' or up arrow key).
     */
    ROTATE_RIGHT,

    /**
     * One or more lines were cleared (1-3 lines).
     * Triggers line clear animation and scoring update.
     */
    LINE_CLEARED,

    /**
     * Four lines were cleared simultaneously (Tetris).
     * Triggers special animation and bonus scoring.
     */
    TETRIS_CLEARED,

    /**
     * Player score was updated.
     * Triggers score display update and potentially high score check.
     */
    SCORE_UPDATED,

    /**
     * Player advanced to the next level.
     * Triggers level display update and game speed increase.
     */
    LEVEL_UP
}