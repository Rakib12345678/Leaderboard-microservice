package com.leaderboard.write.application.service;

import com.leaderboard.common.dto.CreateLeaderboardRequest;
import com.leaderboard.common.dto.LeaderboardDefinitionDto;
import com.leaderboard.common.enums.LeaderboardStatus;
import com.leaderboard.event.LeaderboardCreatedEvent;
import com.leaderboard.write.application.port.in.CreateLeaderboardUseCase;
import com.leaderboard.write.application.port.out.EventPublisherPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class CreateLeaderboardService implements CreateLeaderboardUseCase {

    private static final Logger log = LoggerFactory.getLogger(CreateLeaderboardService.class);

    private final EventPublisherPort eventPublisher;

    public CreateLeaderboardService(EventPublisherPort eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @Override
    public LeaderboardDefinitionDto createLeaderboard(CreateLeaderboardRequest request) {
        String eventId = UUID.randomUUID().toString();
        long now = System.currentTimeMillis();
        Instant nowInstant = Instant.now();

        LeaderboardStatus status = request.status() != null
                ? request.status()
                : LeaderboardStatus.ACTIVE;

        LeaderboardCreatedEvent event = new LeaderboardCreatedEvent(
                request.leaderboardId(),
                request.name(),
                request.entityType(),
                request.rankingType(),
                request.updateMode(),
                request.resetPolicy(),
                eventId,
                now,
                null
        );

        eventPublisher.publish(event);

        log.info("Leaderboard creation accepted: leaderboardId={} name={} entityType={} rankingType={} status={}",
                request.leaderboardId(), request.name(), request.entityType(),
                request.rankingType(), status);

        return new LeaderboardDefinitionDto(
                null,
                request.leaderboardId(),
                request.name(),
                request.entityType(),
                request.rankingType(),
                request.updateMode(),
                request.resetPolicy(),
                status,
                nowInstant,
                nowInstant
        );
    }
}