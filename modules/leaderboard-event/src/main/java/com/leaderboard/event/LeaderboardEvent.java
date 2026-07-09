package com.leaderboard.event;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

/**
 * Sealed interface marking all leaderboard event types.
 *
 * <p>Jackson uses the {@code @type} discriminator for polymorphic deserialization.</p>
 */
@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "@type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = LeaderboardCreatedEvent.class, name = "LEADERBOARD_CREATED"),
        @JsonSubTypes.Type(value = ScoreUpdatedEvent.class, name = "SCORE_UPDATED"),
        @JsonSubTypes.Type(value = LeaderboardResetEvent.class, name = "LEADERBOARD_RESET")
})
public sealed interface LeaderboardEvent
        permits LeaderboardCreatedEvent, ScoreUpdatedEvent, LeaderboardResetEvent {

    /**
     * Returns the event type discriminator.
     */
    EventType getEventType();

    /**
     * Returns the leaderboard ID this event pertains to.
     */
    String getLeaderboardId();

    /**
     * Returns a unique event ID for idempotency.
     */
    String getEventId();

    /**
     * Returns the timestamp (epoch millis) when this event was created.
     */
    long getTimestamp();
}