package com.leaderboard.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Response DTO for a rank query.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record RankResponse(
        String leaderboardId,
        String entityId,
        Long rank,
        Long score
) {}