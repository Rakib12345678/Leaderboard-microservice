package com.leaderboard.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.leaderboard.common.enums.LeaderboardStatus;
import com.leaderboard.common.enums.RankingType;
import com.leaderboard.common.enums.ResetPolicy;
import com.leaderboard.common.enums.UpdateMode;

import java.time.Instant;

/**
 * Full leaderboard definition DTO — used for responses and inter-service communication.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record LeaderboardDefinitionDto(
        Long id,
        String leaderboardId,
        String name,
        String entityType,
        RankingType rankingType,
        UpdateMode updateMode,
        ResetPolicy resetPolicy,
        LeaderboardStatus status,
        Instant createdAt,
        Instant updatedAt
) {}