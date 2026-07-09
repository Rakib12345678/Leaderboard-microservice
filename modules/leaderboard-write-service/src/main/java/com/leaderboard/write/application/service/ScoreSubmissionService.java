package com.leaderboard.write.application.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.leaderboard.common.constant.ApiConstants;
import com.leaderboard.common.dto.ScoreUpdateRequest;
import com.leaderboard.common.dto.ScoreUpdateResponse;
import com.leaderboard.event.ScoreUpdatedEvent;
import com.leaderboard.write.application.port.in.SubmitScoreUseCase;
import com.leaderboard.write.application.port.out.EventPublisherPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class ScoreSubmissionService implements SubmitScoreUseCase {

    private static final Logger log = LoggerFactory.getLogger(ScoreSubmissionService.class);

    private final EventPublisherPort eventPublisher;
    private final Cache<String, Boolean> idempotencyCache;

    public ScoreSubmissionService(EventPublisherPort eventPublisher,
                                  Cache<String, Boolean> idempotencyCache) {
        this.eventPublisher = eventPublisher;
        this.idempotencyCache = idempotencyCache;
    }

    @Override
    public ScoreUpdateResponse submitScore(ScoreUpdateRequest request, String idempotencyKey) {
        // Idempotency check
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            String cacheKey = request.leaderboardId() + ":" + idempotencyKey;
            Boolean cached = idempotencyCache.getIfPresent(cacheKey);
            if (cached != null) {
                log.info("Duplicate idempotency key detected: leaderboardId={} key={}",
                        request.leaderboardId(), idempotencyKey);
                return new ScoreUpdateResponse(
                        request.leaderboardId(),
                        request.entityId(),
                        request.score(),
                        "DUPLICATE",
                        Instant.now()
                );
            }
            idempotencyCache.put(cacheKey, true);
        }

        String eventId = UUID.randomUUID().toString();
        long now = System.currentTimeMillis();

        ScoreUpdatedEvent event = new ScoreUpdatedEvent(
                request.leaderboardId(),
                request.entityId(),
                request.score(),
                request.updateMode(),
                eventId,
                now,
                null
        );

        eventPublisher.publish(event);

        log.info("Score update accepted: leaderboardId={} entityId={} score={} mode={} eventId={}",
                request.leaderboardId(), request.entityId(), request.score(),
                request.updateMode(), eventId);

        return new ScoreUpdateResponse(
                request.leaderboardId(),
                request.entityId(),
                request.score(),
                "ACCEPTED",
                Instant.now()
        );
    }
}