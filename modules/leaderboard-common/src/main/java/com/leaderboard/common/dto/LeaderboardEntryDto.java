package com.leaderboard.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Represents a single entry on a leaderboard — an entity with its rank and score.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record LeaderboardEntryDto(
        int rank,
        String entityId,
        long score
) {}