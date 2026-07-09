package com.leaderboard.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * Response DTO for the "around me" query — shows an entity's rank
 * plus a window of neighbors above and below.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AroundMeResponse(
        String leaderboardId,
        String entityId,
        Long currentEntityRank,
        Long currentEntityScore,
        List<LeaderboardEntryDto> entries
) {}