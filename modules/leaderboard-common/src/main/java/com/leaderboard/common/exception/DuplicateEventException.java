package com.leaderboard.common.exception;

/**
 * Thrown when a duplicate event is detected — used for idempotency enforcement.
 */
public class DuplicateEventException extends RuntimeException {

    private final String eventId;

    public DuplicateEventException(String eventId) {
        super("Duplicate event detected: " + eventId);
        this.eventId = eventId;
    }

    public String getEventId() {
        return eventId;
    }
}