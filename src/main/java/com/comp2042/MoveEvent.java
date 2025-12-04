package com.comp2042;

import java.util.List;

/**
 * Immutable container class representing a game movement or state change event.
 *
 * <p>This class encapsulates information about events that occur during gameplay,
 * such as brick movements, rotations, line clears, score updates, and level changes.
 * It uses a generic {@code eventData} field to carry type-specific information
 * for different event types.</p>
 *
 * <p><strong>Design Purpose:</strong> Provides a unified way to pass event information
 * between game components (GUI, controller, sound system, etc.) while maintaining
 * type safety through helper methods for specific event types.</p>
 *
 * <p><strong>Key Features:</strong></p>
 * <ul>
 *   <li>Immutable design for thread safety</li>
 *   <li>Type-safe event data access through helper methods</li>
 *   <li>Supports all game event types defined in {@link EventType}</li>
 *   <li>Generic event data storage for flexibility</li>
 *   <li>Clear separation of event type, source, and data</li>
 * </ul>
 *
 * <p><strong>Event Data Mapping:</strong></p>
 * <table border="1">
 *   <tr>
 *     <th>Event Type</th>
 *     <th>Expected eventData Type</th>
 *     <th>Helper Method</th>
 *     <th>Description</th>
 *   </tr>
 *   <tr>
 *     <td>{@link EventType#DOWN}, {@link EventType#LEFT}, {@link EventType#RIGHT}</td>
 *     <td>null or movement-specific data</td>
 *     <td>-</td>
 *     <td>Basic movement events</td>
 *   </tr>
 *   <tr>
 *     <td>{@link EventType#ROTATE}, {@link EventType#ROTATE_LEFT}, {@link EventType#ROTATE_RIGHT}</td>
 *     <td>null or rotation-specific data</td>
 *     <td>-</td>
 *     <td>Rotation events</td>
 *   </tr>
 *   <tr>
 *     <td>{@link EventType#LINE_CLEARED}</td>
 *     <td>{@link Integer} (lines cleared) or {@link List}&lt;{@link Integer}&gt; (rows)</td>
 *     <td>{@link #getLinesCleared()}, {@link #getClearedRows()}</td>
 *     <td>Line clearing event (1-3 lines)</td>
 *   </tr>
 *   <tr>
 *     <td>{@link EventType#TETRIS_CLEARED}</td>
 *     <td>{@link List}&lt;{@link Integer}&gt; (rows)</td>
 *     <td>{@link #getClearedRows()}</td>
 *     <td>Tetris event (4 lines cleared)</td>
 *   </tr>
 *   <tr>
 *     <td>{@link EventType#SCORE_UPDATED}</td>
 *     <td>{@link Integer} (score delta)</td>
 *     <td>{@link #getScoreDelta()}</td>
 *     <td>Score change event</td>
 *   </tr>
 *   <tr>
 *     <td>{@link EventType#LEVEL_UP}</td>
 *     <td>{@link Integer} (new level)</td>
 *     <td>{@link #getNewLevel()}</td>
 *     <td>Level progression event</td>
 *   </tr>
 * </table>
 *
 * <p><strong>Thread Safety:</strong> This class is immutable and therefore thread-safe.
 * All fields are final, and the generic event data should also be immutable or
 * treated as immutable after construction.</p>
 *
 * @see EventType
 * @see EventSource
 * @version 1.0
 * @since 2024
 */
public final class MoveEvent {

    /** The type of event that occurred (movement, rotation, game state change) */
    private final EventType eventType;

    /** The source that triggered this event (user input, system timer, AI, etc.) */
    private final EventSource eventSource;

    /** Generic event data whose meaning depends on the eventType */
    private final Object eventData;

    /**
     * Constructs a MoveEvent with event type and source, but no additional data.
     *
     * <p>Use this constructor for simple events that don't require additional
     * information, such as basic movements or rotations.</p>
     *
     * @param eventType The type of event that occurred. Must not be null.
     * @param eventSource The source that triggered this event. Must not be null.
     *
     * @throws NullPointerException if {@code eventType} or {@code eventSource} is null
     *
     * @see #MoveEvent(EventType, EventSource, Object) For events with data
     */
    public MoveEvent(EventType eventType, EventSource eventSource) {
        this(eventType, eventSource, null);
    }

    /**
     * Constructs a MoveEvent with event type, source, and additional data.
     *
     * <p>Use this constructor for events that require additional information,
     * such as line clears (number of lines), score updates (score delta),
     * or level changes (new level).</p>
     *
     * <p><strong>Event Data Guidelines:</strong></p>
     * <ul>
     *   <li>For {@link EventType#LINE_CLEARED}: Use {@link Integer} for lines cleared
     *       or {@link List}&lt;{@link Integer}&gt; for specific row indices</li>
     *   <li>For {@link EventType#TETRIS_CLEARED}: Use {@link List}&lt;{@link Integer}&gt;
     *       for the four row indices cleared</li>
     *   <li>For {@link EventType#SCORE_UPDATED}: Use {@link Integer} for score change</li>
     *   <li>For {@link EventType#LEVEL_UP}: Use {@link Integer} for new level</li>
     *   <li>For other event types: Use null or type-specific data as needed</li>
     * </ul>
     *
     * @param eventType The type of event that occurred. Must not be null.
     * @param eventSource The source that triggered this event. Must not be null.
     * @param eventData Additional data associated with the event. May be null.
     *                  The type should match the expected type for the eventType.
     *
     * @throws NullPointerException if {@code eventType} or {@code eventSource} is null
     */
    public MoveEvent(EventType eventType, EventSource eventSource, Object eventData) {
        // Validate required parameters
        if (eventType == null) {
            throw new NullPointerException("eventType must not be null");
        }
        if (eventSource == null) {
            throw new NullPointerException("eventSource must not be null");
        }

        this.eventType = eventType;
        this.eventSource = eventSource;
        this.eventData = eventData;
    }

    /**
     * Returns the type of event that occurred.
     *
     * @return The {@link EventType} describing what kind of event this is.
     *         Never null.
     */
    public EventType getEventType() {
        return eventType;
    }

    /**
     * Returns the source that triggered this event.
     *
     * <p>The source indicates how the event was initiated, which can be useful
     * for different handling logic, logging, or analytics.</p>
     *
     * @return The {@link EventSource} indicating who or what caused the event.
     *         Never null.
     */
    public EventSource getEventSource() {
        return eventSource;
    }

    /**
     * Returns the generic event data associated with this event.
     *
     * <p><strong>Warning:</strong> Direct use of this method requires type casting
     * and knowledge of the expected data type for each event type. Prefer using
     * the type-safe helper methods like {@link #getLinesCleared()},
     * {@link #getScoreDelta()}, etc.</p>
     *
     * @return The event data object, whose type depends on the event type.
     *         May be null if no additional data was provided.
     *
     * @see #getLinesCleared()
     * @see #getClearedRows()
     * @see #getScoreDelta()
     * @see #getNewLevel()
     */
    public Object getEventData() {
        return eventData;
    }

    // ==================== TYPE-SAFE HELPER METHODS ====================

    /**
     * Returns the number of lines cleared for LINE_CLEARED events.
     *
     * <p>This helper method provides type-safe access to the event data
     * for line clearing events. It returns 0 for non-LINE_CLEARED events
     * or if the event data is not an Integer.</p>
     *
     * <p><strong>Usage:</strong></p>
     * <pre>
     * MoveEvent event = new MoveEvent(EventType.LINE_CLEARED, EventSource.USER, 3);
     * int linesCleared = event.getLinesCleared(); // Returns 3
     * </pre>
     *
     * @return The number of lines cleared as an integer, or 0 if this is not
     *         a LINE_CLEARED event or the event data is not an Integer.
     *
     * @see EventType#LINE_CLEARED
     */
    public int getLinesCleared() {
        if (eventType == EventType.LINE_CLEARED && eventData instanceof Integer) {
            return (Integer) eventData;
        }
        return 0;
    }

    /**
     * Returns the list of row indices that were cleared for line clear events.
     *
     * <p>This helper method provides type-safe access to the event data for
     * both LINE_CLEARED and TETRIS_CLEARED events when they contain a list
     * of row indices. The returned list contains the row numbers (0-based)
     * that were cleared, typically from top to bottom.</p>
     *
     * <p><strong>Usage:</strong></p>
     * <pre>
     * List<Integer> rows = Arrays.asList(15, 16, 17);
     * MoveEvent event = new MoveEvent(EventType.LINE_CLEARED, EventSource.USER, rows);
     * List<Integer> clearedRows = event.getClearedRows(); // Returns the list
     * </pre>
     *
     * @return A {@link List} of {@link Integer} row indices that were cleared,
     *         or null if this is not a line clear event, the event data is not
     *         a List, or the List doesn't contain Integers.
     *
     * @throws ClassCastException if the event data is a List but contains
     *         non-Integer elements (should not happen with proper usage)
     *
     * @see EventType#LINE_CLEARED
     * @see EventType#TETRIS_CLEARED
     */
    @SuppressWarnings("unchecked")
    public List<Integer> getClearedRows() {
        if ((eventType == EventType.LINE_CLEARED || eventType == EventType.TETRIS_CLEARED)
                && eventData instanceof List) {
            // Safe cast because we only store List<Integer> for these event types
            return (List<Integer>) eventData;
        }
        return null;
    }

    /**
     * Returns the score change amount for SCORE_UPDATED events.
     *
     * <p>This helper method provides type-safe access to the event data
     * for score update events. The value represents the change in score
     * (positive for increase, could be negative for penalties).</p>
     *
     * <p><strong>Usage:</strong></p>
     * <pre>
     * MoveEvent event = new MoveEvent(EventType.SCORE_UPDATED, EventSource.USER, 100);
     * int scoreDelta = event.getScoreDelta(); // Returns 100
     * </pre>
     *
     * @return The score change amount as an integer, or 0 if this is not
     *         a SCORE_UPDATED event or the event data is not an Integer.
     *
     * @see EventType#SCORE_UPDATED
     */
    public int getScoreDelta() {
        if (eventType == EventType.SCORE_UPDATED && eventData instanceof Integer) {
            return (Integer) eventData;
        }
        return 0;
    }

    /**
     * Returns the new level for LEVEL_UP events.
     *
     * <p>This helper method provides type-safe access to the event data
     * for level up events. The value represents the new level number
     * after the level increase.</p>
     *
     * <p><strong>Usage:</strong></p>
     * <pre>
     * MoveEvent event = new MoveEvent(EventType.LEVEL_UP, EventSource.USER, 2);
     * int newLevel = event.getNewLevel(); // Returns 2
     * </pre>
     *
     * @return The new level number as an integer, or 0 if this is not
     *         a LEVEL_UP event or the event data is not an Integer.
     *
     * @see EventType#LEVEL_UP
     */
    public int getNewLevel() {
        if (eventType == EventType.LEVEL_UP && eventData instanceof Integer) {
            return (Integer) eventData;
        }
        return 0;
    }

    // ==================== OBJECT METHODS ====================

    /**
     * Returns a string representation of this MoveEvent.
     *
     * <p>The format is: "MoveEvent[type=TYPE, source=SOURCE, data=DATA]"
     * where DATA is either the string representation of eventData or "null".</p>
     *
     * @return A string representation of this MoveEvent
     */
    @Override
    public String toString() {
        return "MoveEvent[type=" + eventType +
                ", source=" + eventSource +
                ", data=" + (eventData != null ? eventData.toString() : "null") + "]";
    }

    /**
     * Compares this MoveEvent with another object for equality.
     *
     * <p>Two MoveEvents are considered equal if they have the same event type,
     * event source, and event data (using {@link Object#equals(Object)} for
     * the event data comparison).</p>
     *
     * @param obj The object to compare with
     * @return true if the objects are equal, false otherwise
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;

        MoveEvent other = (MoveEvent) obj;

        if (eventType != other.eventType) return false;
        if (eventSource != other.eventSource) return false;

        // Handle null event data
        if (eventData == null) {
            return other.eventData == null;
        } else {
            return eventData.equals(other.eventData);
        }
    }

    /**
     * Returns a hash code value for this MoveEvent.
     *
     * @return A hash code value based on event type, source, and data
     */
    @Override
    public int hashCode() {
        int result = eventType.hashCode();
        result = 31 * result + eventSource.hashCode();
        result = 31 * result + (eventData != null ? eventData.hashCode() : 0);
        return result;
    }
}