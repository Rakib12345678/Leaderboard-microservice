package com.leaderboard.common.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.leaderboard.common.enums.LeaderboardStatus;
import com.leaderboard.common.enums.RankingType;
import com.leaderboard.common.enums.ResetPolicy;
import com.leaderboard.common.enums.UpdateMode;
import com.leaderboard.common.validation.ValidLeaderboardId;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for creating a new leaderboard definition.
 *
 * <p>This is the admin API payload. Once a leaderboard is created, any external
 * application (Spotify, YouTube, HackerRank, etc.) can immediately start submitting
 * score updates to it without any code changes.</p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CreateLeaderboardRequest(

        @ValidLeaderboardId
        String leaderboardId,

        @NotBlank(message = "Leaderboard name must not be blank")
        @Size(min = 1, max = 255, message = "Leaderboard name must be between 1 and 255 characters")
        String name,

        @NotBlank(message = "Entity type must not be blank")
        @Size(min = 1, max = 100, message = "Entity type must be between 1 and 100 characters")
        String entityType,

        @NotNull(message = "Ranking type must not be null")
        RankingType rankingType,

        @NotNull(message = "Update mode must not be null")
        UpdateMode updateMode,

        @NotNull(message = "Reset policy must not be null")
        ResetPolicy resetPolicy,

        LeaderboardStatus status
) {}