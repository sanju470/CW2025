package com.comp2042;

/**
 * Enumeration representing different types of game events in a Tetris-like game.
 * This enum categorizes various game actions and state changes that can occur
 * during gameplay, which can be used for event handling, logging, UI updates,
 * and game logic.
 *
 * <p><strong>Event Categories:</strong></p>
 * <ul>
 *   <li><strong>Movement Events:</strong> Brick movement actions (DOWN, LEFT, RIGHT)</li>
 *   <li><strong>Rotation Events:</strong> Brick rotation actions (ROTATE, ROTATE_LEFT, ROTATE_RIGHT)</li>
 *   <li><strong>Gameplay Events:</strong> Significant game state changes (LINE_CLEARED, TETRIS_CLEARED)</li>
 *   <li><strong>Progress Events:</strong> Player progress updates (SCORE_UPDATED, LEVEL_UP)</li>
 * </ul>
 *
 * <p><strong>Event Handling:</strong> These event types can be used with an event
 * bus or observer pattern to decouple game logic from UI updates and other systems.</p>
 */
public enum EventType {

    /**
     * Event triggered when the current brick moves down by one row.
     * This can be initiated by user input (down arrow key) or automatic gravity.
     *
     * <p><strong>Associated Data:</strong> Typically includes the new brick position,
     * whether the brick locked in place, and any rows that were cleared.</p>
     */
    DOWN,

    /**
     * Event triggered when the current brick moves left by one column.
     * This is typically initiated by user input (left arrow key).
     *
     * <p><strong>Associated Data:</strong> Typically includes the new brick position
     * and collision detection results.</p>
     */
    LEFT,

    /**
     * Event triggered when the current brick moves right by one column.
     * This is typically initiated by user input (right arrow key).
     *
     * <p><strong>Associated Data:</strong> Typically includes the new brick position
     * and collision detection results.</p>
     */
    RIGHT,

    /**
     * Event triggered when the current brick rotates.
     * This is a generic rotation event that may rotate clockwise or use
     * a default rotation direction based on game configuration.
     *
     * <p><strong>Note:</strong> For explicit rotation direction, use
     * {@link #ROTATE_LEFT} or {@link #ROTATE_RIGHT} instead.</p>
     */
    ROTATE,

    /**
     * Event triggered when the current brick rotates counter-clockwise (left).
     * This is typically initiated by user input (Z key or similar).
     *
     * <p><strong>Associated Data:</strong> Typically includes the new brick
     * orientation and wall kick adjustment information.</p>
     */
    ROTATE_LEFT,

    /**
     * Event triggered when the current brick rotates clockwise (right).
     * This is typically initiated by user input (X key or up arrow key).
     *
     * <p><strong>Associated Data:</strong> Typically includes the new brick
     * orientation and wall kick adjustment information.</p>
     */
    ROTATE_RIGHT,

    /**
     * Event triggered when one or more rows are cleared from the board.
     * This event occurs after a brick locks in place and completed rows are removed.
     *
     * <p><strong>Associated Data:</strong> Typically includes:
     * <ul>
     *   <li>Number of rows cleared (1-3)</li>
     *   <li>Which specific rows were cleared</li>
     *   <li>Score bonus awarded</li>
     *   <li>Updated board state</li>
     * </ul></p>
     *
     * <p><strong>Note:</strong> For clearing 4 rows (Tetris), use {@link #TETRIS_CLEARED}.</p>
     */
    LINE_CLEARED,

    /**
     * Event triggered when four rows are cleared simultaneously (a "Tetris").
     * This is a special case of line clearing that typically awards bonus points
     * and may trigger special visual effects.
     *
     * <p><strong>Associated Data:</strong> Typically includes:
     * <ul>
     *   <li>Tetris bonus score</li>
     *   <li>Rows that were cleared</li>
     *   <li>Updated board state</li>
     *   <li>Special effect flags</li>
     * </ul></p>
     */
    TETRIS_CLEARED,

    /**
     * Event triggered when the player's score changes.
     * This can occur due to various actions: line clears, brick locks,
     * soft drops, hard drops, or combo bonuses.
     *
     * <p><strong>Associated Data:</strong> Typically includes:
     * <ul>
     *   <li>New score value</li>
     *   <li>Score delta (change amount)</li>
     *   <li>Reason for score change</li>
     *   <li>Combo multiplier if applicable</li>
     * </ul></p>
     */
    SCORE_UPDATED,

    /**
     * Event triggered when the player advances to the next level.
     * Level increases typically occur after clearing a certain number of lines
     * and result in increased game speed (gravity) and possibly other difficulty changes.
     *
     * <p><strong>Associated Data:</strong> Typically includes:
     * <ul>
     *   <li>New level number</li>
     *   <li>Lines cleared to reach this level</li>
     *   <li>New game speed (gravity) value</li>
     *   <li>Level-up bonus score</li>
     * </ul></p>
     */
    LEVEL_UP
}