package com.leaderboard.write.application.port.in;

import com.leaderboard.common.dto.CreateLeaderboardRequest;
import com.leaderboard.common.dto.LeaderboardDefinitionDto;

/**
 * Use case: Create a new leaderboard definition.
 */
public interface CreateLeaderboardUseCase {

    /**
     * Creates a new leaderboard definition and publishes the event to Kafka.
     *
     * @param request the create leaderboard request
     * @return the created leaderboard definition
     */
    LeaderboardDefinitionDto createLeaderboard(CreateLeaderboardRequest request);
}