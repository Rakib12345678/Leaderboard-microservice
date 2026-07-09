package com.leaderboard.write.application.port.in;

import com.leaderboard.common.dto.ScoreUpdateRequest;
import com.leaderboard.common.dto.ScoreUpdateResponse;

/**
 * Use case: Submit a score update to a leaderboard.
 */
public interface SubmitScoreUseCase {

    /**
     * Validates the score update request, generates an event, and publishes it to Kafka.
     *
     * @param request        the score update request
     * @param idempotencyKey optional idempotency key (nullable)
     * @return the response with accepted status
     */
    ScoreUpdateResponse submitScore(ScoreUpdateRequest request, String idempotencyKey);
}