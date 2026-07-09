package com.leaderboard.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

/**
 * Response DTO returned after accepting a score update.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ScoreUpdateResponse(
        String leaderboardId,
        String entityId,
        Long score,
        String status,
        Instant acceptedAt
) {}