package com.leaderboard.event;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.leaderboard.common.enums.RankingType;
import com.leaderboard.common.enums.ResetPolicy;
import com.leaderboard.common.enums.UpdateMode;

/**
 * Event published when a new leaderboard definition is created.
 */
public record LeaderboardCreatedEvent(
        String leaderboardId,
        String name,
        String entityType,
        RankingType rankingType,
        UpdateMode updateMode,
        ResetPolicy resetPolicy,
        String eventId,
        long timestamp,
        EventType eventType
) implements LeaderboardEvent {

    @JsonCreator
    public LeaderboardCreatedEvent(
            @JsonProperty("leaderboardId") String leaderboardId,
            @JsonProperty("name") String name,
            @JsonProperty("entityType") String entityType,
            @JsonProperty("rankingType") RankingType rankingType,
            @JsonProperty("updateMode") UpdateMode updateMode,
            @JsonProperty("resetPolicy") ResetPolicy resetPolicy,
            @JsonProperty("eventId") String eventId,
            @JsonProperty("timestamp") long timestamp,
            @JsonProperty("eventType") EventType eventType) {
        this.leaderboardId = leaderboardId;
        this.name = name;
        this.entityType = entityType;
        this.rankingType = rankingType;
        this.updateMode = updateMode;
        this.resetPolicy = resetPolicy;
        this.eventId = eventId;
        this.timestamp = timestamp;
        this.eventType = eventType == null ? EventType.LEADERBOARD_CREATED : eventType;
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
