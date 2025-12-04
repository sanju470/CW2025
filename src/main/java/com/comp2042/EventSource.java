package com.comp2042;

/**
 * Enumeration representing the source of game events in a Tetris-like game.
 * This enum distinguishes between different origins of game actions, which is
 * useful for logging, analytics, and handling events differently based on their source.
 *
 * <p><strong>Usage Examples:</strong></p>
 * <ul>
 *   <li>Differentiating between user-initiated moves and automated moves</li>
 *   <li>Adjusting game behavior based on event source</li>
 *   <li>Logging user interactions separately from system events</li>
 *   <li>Implementing different validation rules for different event sources</li>
 * </ul>
 */
public enum EventSource {

    /**
     * Represents an event initiated directly by the user.
     * This includes keyboard input, mouse clicks, touch gestures, or other
     * direct user interactions with the game interface.
     *
     * <p><strong>Typical Examples:</strong></p>
     * <ul>
     *   <li>Pressing arrow keys to move a brick</li>
     *   <li>Clicking buttons in the game interface</li>
     *   <li>Touch screen gestures on mobile devices</li>
     * </ul>
     */
    USER,

    /**
     * Represents an event initiated by a background thread or timer.
     * This typically includes automated game actions that occur at regular intervals
     * without direct user input.
     *
     * <p><strong>Typical Examples:</strong></p>
     * <ul>
     *   <li>Automatic brick descent (gravity)</li>
     *   <li>Timer-based game updates</li>
     *   <li>Background game logic processing</li>
     * </ul>
     */
    THREAD,

    /**
     * Represents an event initiated by automated game logic or AI.
     * This includes actions triggered by the game system itself, such as
     * automated responses to game state changes.
     *
     * <p><strong>Typical Examples:</strong></p>
     * <ul>
     *   <li>AI-controlled moves in single-player mode</li>
     *   <li>Automatic game state transitions</li>
     *   <li>System-initiated game restarts or pauses</li>
     *   <li>Demo mode or automatic play features</li>
     * </ul>
     */
    AUTO
}