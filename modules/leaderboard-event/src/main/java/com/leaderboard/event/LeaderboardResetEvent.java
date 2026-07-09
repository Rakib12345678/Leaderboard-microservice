package com.leaderboard.event;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Event published when a leaderboard is reset (manually or via scheduled reset policy).
 */
public record LeaderboardResetEvent(
        String leaderboardId,
        String resetReason,
        String eventId,
        long timestamp,
        EventType eventType
) implements LeaderboardEvent {

    @JsonCreator
    public LeaderboardResetEvent(
            @JsonProperty("leaderboardId") String leaderboardId,
            @JsonProperty("resetReason") String resetReason,
            @JsonProperty("eventId") String eventId,
            @JsonProperty("timestamp") long timestamp,
            @JsonProperty("eventType") EventType eventType) {
        this.leaderboardId = leaderboardId;
        this.resetReason = resetReason;
        this.eventId = eventId;
        this.timestamp = timestamp;
        this.eventType = eventType == null ? EventType.LEADERBOARD_RESET : eventType;
    }

    @Override
    public String getLeaderboardId() { return leaderboardId; }

    @Override
    public String getEventId() { return eventId; }

    @Override
    public long getTimestamp() { return timestamp; }

    @Override
    public EventType getEventType() { return eventType; }
}
