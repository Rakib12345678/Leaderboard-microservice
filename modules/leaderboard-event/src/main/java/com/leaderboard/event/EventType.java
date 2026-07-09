package com.leaderboard.event;

/**
 * Enumeration of all event types in the Leaderboard Platform.
 *
 * <p>These are used as Kafka message headers for routing and deserialization.</p>
 */
public enum EventType {

    LEADERBOARD_CREATED,
    SCORE_UPDATED,
    LEADERBOARD_RESET
}