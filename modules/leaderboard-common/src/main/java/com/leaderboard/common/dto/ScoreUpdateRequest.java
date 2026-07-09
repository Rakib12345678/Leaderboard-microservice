package com.leaderboard.common.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.leaderboard.common.enums.UpdateMode;
import com.leaderboard.common.validation.ValidLeaderboardId;
import com.leaderboard.common.validation.ValidEntityId;
import jakarta.validation.constraints.NotNull;

/**
 * Request DTO for submitting a score update to a leaderboard.
 *
 * <p>This is the primary write API payload. The client identifies the leaderboard,
 * the entity, the score (or delta), and the update mode.</p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ScoreUpdateRequest(

        @ValidLeaderboardId
        String leaderboardId,

        @ValidEntityId
        String entityId,

        @NotNull(message = "Score must not be null")
        Long score,

        @NotNull(message = "Update mode must not be null")
        UpdateMode updateMode
) {}