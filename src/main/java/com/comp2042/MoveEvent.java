package com.comp2042;

import java.util.List;

public final class MoveEvent {
    private final EventType eventType;
    private final EventSource eventSource;
    private final Object eventData; // Generic data for events like line clears

    public MoveEvent(EventType eventType, EventSource eventSource) {
        this(eventType, eventSource, null);
    }

    public MoveEvent(EventType eventType, EventSource eventSource, Object eventData) {
        this.eventType = eventType;
        this.eventSource = eventSource;
        this.eventData = eventData;
    }

    public EventType getEventType() {
        return eventType;
    }

    public EventSource getEventSource() {
        return eventSource;
    }

    public Object getEventData() {
        return eventData;
    }

    // Helper methods for specific event types
    public int getLinesCleared() {
        if (eventType == EventType.LINE_CLEARED && eventData instanceof Integer) {
            return (Integer) eventData;
        }
        return 0;
    }

    public List<Integer> getClearedRows() {
        if ((eventType == EventType.LINE_CLEARED || eventType == EventType.TETRIS_CLEARED)
                && eventData instanceof List) {
            @SuppressWarnings("unchecked")
            List<Integer> rows = (List<Integer>) eventData;
            return rows;
        }
        return null;
    }

    public int getScoreDelta() {
        if (eventType == EventType.SCORE_UPDATED && eventData instanceof Integer) {
            return (Integer) eventData;
        }
        return 0;
    }

    public int getNewLevel() {
        if (eventType == EventType.LEVEL_UP && eventData instanceof Integer) {
            return (Integer) eventData;
        }
        return 0;
    }
}