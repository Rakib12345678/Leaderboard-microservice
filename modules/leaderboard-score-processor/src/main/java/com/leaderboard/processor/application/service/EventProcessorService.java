package com.leaderboard.processor.application.service;

import com.leaderboard.common.enums.LeaderboardStatus;
import com.leaderboard.event.LeaderboardCreatedEvent;
import com.leaderboard.event.LeaderboardResetEvent;
import com.leaderboard.event.ScoreUpdatedEvent;
import com.leaderboard.processor.infrastructure.postgres.entity.LeaderboardDefinitionEntity;
import com.leaderboard.processor.infrastructure.postgres.entity.LeaderboardScoreEntity;
import com.leaderboard.processor.infrastructure.postgres.repository.JpaLeaderboardDefinitionRepository;
import com.leaderboard.processor.infrastructure.postgres.repository.JpaScoreRepository;
import com.leaderboard.processor.infrastructure.redis.RedisScoreRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class EventProcessorService {

    private static final Logger log = LoggerFactory.getLogger(EventProcessorService.class);

    private final RedisScoreRepository redisScoreRepository;
    private final JpaScoreRepository jpaScoreRepository;
    private final JpaLeaderboardDefinitionRepository leaderboardDefinitionRepository;

    public EventProcessorService(RedisScoreRepository redisScoreRepository,
                                  JpaScoreRepository jpaScoreRepository,
                                  JpaLeaderboardDefinitionRepository leaderboardDefinitionRepository) {
        this.redisScoreRepository = redisScoreRepository;
        this.jpaScoreRepository = jpaScoreRepository;
        this.leaderboardDefinitionRepository = leaderboardDefinitionRepository;
    }

    @Transactional
    public void processScoreUpdate(ScoreUpdatedEvent event) {
        // Idempotency check — Java records use xxx() not getXxx()
        if (redisScoreRepository.isEventProcessed(event.leaderboardId(), event.eventId())) {
            log.info("Skipping duplicate event: leaderboardId={} eventId={}",
                    event.leaderboardId(), event.eventId());
            return;
        }

        // Verify leaderboard exists
        LeaderboardDefinitionEntity definition = leaderboardDefinitionRepository
                .findByLeaderboardId(event.leaderboardId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Leaderboard not found: " + event.leaderboardId()));

        if (definition.getStatus() != LeaderboardStatus.ACTIVE) {
            log.warn("Skipping score update for non-active leaderboard: leaderboardId={} status={}",
                    event.leaderboardId(), definition.getStatus());
            return;
        }

        // Update Redis sorted set
        redisScoreRepository.updateScore(
                event.leaderboardId(),
                event.entityId(),
                event.score(),
                event.updateMode()
        );

        // Get the current score from Redis to ensure consistency
        Double currentScore = redisScoreRepository.getScore(
                event.leaderboardId(), event.entityId());

        // Upsert PostgreSQL
        LeaderboardScoreEntity scoreEntity = new LeaderboardScoreEntity();
        scoreEntity.setLeaderboardId(event.leaderboardId());
        scoreEntity.setEntityId(event.entityId());
        scoreEntity.setScore(currentScore != null ? currentScore.longValue() : event.score());
        scoreEntity.setUpdatedAt(Instant.now());

        jpaScoreRepository.save(scoreEntity);

        log.info("Processed score update: leaderboardId={} entityId={} mode={} score={} finalScore={}",
                event.leaderboardId(), event.entityId(), event.updateMode(),
                event.score(), currentScore);
    }

    @Transactional
    public void processLeaderboardCreated(LeaderboardCreatedEvent event) {
        if (redisScoreRepository.isEventProcessed(event.leaderboardId(), event.eventId())) {
            log.info("Skipping duplicate leaderboard creation: leaderboardId={} eventId={}",
                    event.leaderboardId(), event.eventId());
            return;
        }

        if (leaderboardDefinitionRepository.existsByLeaderboardId(event.leaderboardId())) {
            log.info("Leaderboard already exists: leaderboardId={}", event.leaderboardId());
            return;
        }

        LeaderboardDefinitionEntity entity = new LeaderboardDefinitionEntity();
        entity.setLeaderboardId(event.leaderboardId());
        entity.setName(event.name());
        entity.setEntityType(event.entityType());
        entity.setRankingType(event.rankingType());
        entity.setUpdateMode(event.updateMode());
        entity.setResetPolicy(event.resetPolicy());
        entity.setStatus(LeaderboardStatus.ACTIVE);

        leaderboardDefinitionRepository.save(entity);

        log.info("Created leaderboard: leaderboardId={} name={} entityType={} rankingType={}",
                event.leaderboardId(), event.name(), event.entityType(), event.rankingType());
    }

    @Transactional
    public void processLeaderboardReset(LeaderboardResetEvent event) {
        if (redisScoreRepository.isEventProcessed(event.leaderboardId(), event.eventId())) {
            log.info("Skipping duplicate reset: leaderboardId={} eventId={}",
                    event.leaderboardId(), event.eventId());
            return;
        }

        redisScoreRepository.deleteLeaderboard(event.leaderboardId());

        // Delete all scores for this leaderboard from PostgreSQL
        var scores = jpaScoreRepository.findAll();
        scores.stream()
                .filter(s -> s.getLeaderboardId().equals(event.leaderboardId()))
                .forEach(jpaScoreRepository::delete);

        log.info("Reset leaderboard: leaderboardId={} reason={}",
                event.leaderboardId(), event.resetReason());
    }
}