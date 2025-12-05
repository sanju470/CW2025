package com.comp2042;

import java.util.List;

/**
 * Immutable data transfer object representing a game movement or state change event.
 * Contains event type, source information, and optional event-specific data.
 * Used for communication between game components with type-safe data accessors.
 */
public final class MoveEvent {

    private final EventType eventType;
    private final EventSource eventSource;
    private final Object eventData;

    /**
     * Constructs a MoveEvent with type and source only (no event data).
     *
     * @param eventType The type of event (must not be null)
     * @param eventSource The source of the event (must not be null)
     * @throws NullPointerException if eventType or eventSource is null
     */
    public MoveEvent(EventType eventType, EventSource eventSource) {
        this(eventType, eventSource, null);
    }

    /**
     * Constructs a MoveEvent with type, source, and optional event data.
     *
     * @param eventType The type of event (must not be null)
     * @param eventSource The source of the event (must not be null)
     * @param eventData Optional event-specific data (may be null)
     * @throws NullPointerException if eventType or eventSource is null
     */
    public MoveEvent(EventType eventType, EventSource eventSource, Object eventData) {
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
     * Gets the type of this event.
     *
     * @return The EventType enum value
     */
    public EventType getEventType() {
        return eventType;
    }

    /**
     * Gets the source of this event.
     *
     * @return The EventSource enum value
     */
    public EventSource getEventSource() {
        return eventSource;
    }

    /**
     * Gets the raw event data object (may be null).
     *
     * @return The event data object, or null if no data was provided
     */
    public Object getEventData() {
        return eventData;
    }

    /**
     * Gets the number of lines cleared from a LINE_CLEARED event.
     * Returns 0 if this is not a LINE_CLEARED event or data is invalid.
     *
     * @return Number of lines cleared, or 0 if not applicable
     */
    public int getLinesCleared() {
        if (eventType == EventType.LINE_CLEARED && eventData instanceof Integer) {
            return (Integer) eventData;
        }
        return 0;
    }

    /**
     * Gets the list of cleared row indices from a line clear event.
     * Returns null if this is not a line clear event or data is invalid.
     *
     * @return List of cleared row indices, or null if not applicable
     * @throws ClassCastException if eventData is not a List of Integer
     */
    @SuppressWarnings("unchecked")
    public List<Integer> getClearedRows() {
        if ((eventType == EventType.LINE_CLEARED || eventType == EventType.TETRIS_CLEARED)
                && eventData instanceof List) {
            return (List<Integer>) eventData;
        }
        return null;
    }

    /**
     * Gets the score delta from a SCORE_UPDATED event.
     * Returns 0 if this is not a SCORE_UPDATED event or data is invalid.
     *
     * @return Score change amount, or 0 if not applicable
     */
    public int getScoreDelta() {
        if (eventType == EventType.SCORE_UPDATED && eventData instanceof Integer) {
            return (Integer) eventData;
        }
        return 0;
    }

    /**
     * Gets the new level from a LEVEL_UP event.
     * Returns 0 if this is not a LEVEL_UP event or data is invalid.
     *
     * @return New level number, or 0 if not applicable
     */
    public int getNewLevel() {
        if (eventType == EventType.LEVEL_UP && eventData instanceof Integer) {
            return (Integer) eventData;
        }
        return 0;
    }

    /**
     * Returns a string representation of the MoveEvent.
     *
     * @return String in format: "MoveEvent[type=TYPE, source=SOURCE, data=DATA]"
     */
    @Override
    public String toString() {
        return "MoveEvent[type=" + eventType +
                ", source=" + eventSource +
                ", data=" + (eventData != null ? eventData.toString() : "null") + "]";
    }

    /**
     * Compares this MoveEvent with another object for equality.
     * Two MoveEvents are equal if they have the same type, source, and data.
     *
     * @param obj The object to compare with
     * @return true if objects are equal, false otherwise
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;

        MoveEvent other = (MoveEvent) obj;

        if (eventType != other.eventType) return false;
        if (eventSource != other.eventSource) return false;

        if (eventData == null) {
            return other.eventData == null;
        } else {
            return eventData.equals(other.eventData);
        }
    }

    /**
     * Returns a hash code value for the MoveEvent.
     *
     * @return Hash code based on event type, source, and data
     */
    @Override
    public int hashCode() {
        int result = eventType.hashCode();
        result = 31 * result + eventSource.hashCode();
        result = 31 * result + (eventData != null ? eventData.hashCode() : 0);
        return result;
    }
}