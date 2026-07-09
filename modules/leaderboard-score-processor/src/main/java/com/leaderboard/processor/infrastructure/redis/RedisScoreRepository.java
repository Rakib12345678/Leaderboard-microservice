package com.leaderboard.processor.infrastructure.redis;

import com.leaderboard.common.enums.UpdateMode;
import com.leaderboard.common.util.RedisKeyBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;

@Repository
public class RedisScoreRepository {

    private static final Logger log = LoggerFactory.getLogger(RedisScoreRepository.class);

    private final StringRedisTemplate redisTemplate;

    public RedisScoreRepository(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * Updates a score in the Redis sorted set based on the update mode.
     *
     * @param leaderboardId the leaderboard ID
     * @param entityId      the entity ID
     * @param scoreOrDelta  the score value (absolute for SET, delta for INCREMENT/DECREMENT)
     * @param updateMode    how to apply the score
     */
    public void updateScore(String leaderboardId, String entityId, long scoreOrDelta, UpdateMode updateMode) {
        String key = RedisKeyBuilder.leaderboardKey(leaderboardId);

        switch (updateMode) {
            case SET -> {
                redisTemplate.opsForZSet().add(key, entityId, scoreOrDelta);
                log.debug("SET score: key={} entityId={} score={}", key, entityId, scoreOrDelta);
            }
            case INCREMENT -> {
                redisTemplate.opsForZSet().incrementScore(key, entityId, scoreOrDelta);
                log.debug("INCREMENT score: key={} entityId={} delta={}", key, entityId, scoreOrDelta);
            }
            case DECREMENT -> {
                redisTemplate.opsForZSet().incrementScore(key, entityId, -scoreOrDelta);
                log.debug("DECREMENT score: key={} entityId={} delta={}", key, entityId, scoreOrDelta);
            }
        }
    }

    /**
     * Gets the current score for an entity.
     *
     * @return the score, or null if the entity is not in the sorted set
     */
    public Double getScore(String leaderboardId, String entityId) {
        String key = RedisKeyBuilder.leaderboardKey(leaderboardId);
        return redisTemplate.opsForZSet().score(key, entityId);
    }

    /**
     * Removes an entity from the leaderboard.
     */
    public void removeEntity(String leaderboardId, String entityId) {
        String key = RedisKeyBuilder.leaderboardKey(leaderboardId);
        redisTemplate.opsForZSet().remove(key, entityId);
    }

    /**
     * Deletes the entire leaderboard sorted set (used for resets).
     */
    public void deleteLeaderboard(String leaderboardId) {
        String key = RedisKeyBuilder.leaderboardKey(leaderboardId);
        redisTemplate.delete(key);
        log.info("Deleted Redis key: {}", key);
    }

    /**
     * Checks if an event has already been processed (idempotency).
     *
     * @return true if the event was already processed
     */
    public boolean isEventProcessed(String leaderboardId, String eventId) {
        String key = RedisKeyBuilder.idempotencyKey(leaderboardId, eventId);
        Boolean result = redisTemplate.opsForValue().setIfAbsent(key, "1", Duration.ofHours(24));
        return Boolean.FALSE.equals(result);
    }
}