package com.leaderboard.event;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.leaderboard.common.enums.UpdateMode;

/**
 * Event published when a score update is submitted for a leaderboard.
 */
public record ScoreUpdatedEvent(
        String leaderboardId,
        String entityId,
        long score,
        UpdateMode updateMode,
        String eventId,
        long timestamp,
        EventType eventType
) implements LeaderboardEvent {

    @JsonCreator
    public ScoreUpdatedEvent(
            @JsonProperty("leaderboardId") String leaderboardId,
            @JsonProperty("entityId") String entityId,
            @JsonProperty("score") long score,
            @JsonProperty("updateMode") UpdateMode updateMode,
            @JsonProperty("eventId") String eventId,
            @JsonProperty("timestamp") long timestamp,
            @JsonProperty("eventType") EventType eventType) {
        this.leaderboardId = leaderboardId;
        this.entityId = entityId;
        this.score = score;
        this.updateMode = updateMode;
        this.eventId = eventId;
        this.timestamp = timestamp;
        this.eventType = eventType == null ? EventType.SCORE_UPDATED : eventType;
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
