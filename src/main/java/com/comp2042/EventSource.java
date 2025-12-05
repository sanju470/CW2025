package com.comp2042;

/**
 * Enumeration representing the source of a game event or action.
 * Used to distinguish between user-initiated actions, automated system actions,
 * and thread/background operations for handling and logging purposes.
 */
public enum EventSource {

    /**
     * Event originated from direct user input (keyboard, mouse, etc.).
     * Examples: Player pressing arrow keys, rotating bricks, pausing game.
     */
    USER,

    /**
     * Event originated from a system thread or background process.
     * Examples: Automatic brick descent, game timer events, AI moves.
     */
    THREAD,

    /**
     * Event originated from automated system logic (non-thread).
     * Examples: Game state transitions, automatic row clearing, scoring updates.
     */
    AUTO
}