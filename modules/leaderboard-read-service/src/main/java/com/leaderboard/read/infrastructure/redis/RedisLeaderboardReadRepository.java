package com.leaderboard.read.infrastructure.redis;

import com.leaderboard.common.util.RedisKeyBuilder;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations.TypedTuple;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Read-only Redis repository for querying leaderboard sorted sets.
 *
 * <p>This service NEVER writes to Redis. It only executes read operations
 * (ZREVRANGE, ZRANGE, ZREVRANK, ZRANK, ZSCORE).</p>
 */
@Repository
public class RedisLeaderboardReadRepository {

    private final StringRedisTemplate redisTemplate;

    public RedisLeaderboardReadRepository(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * Returns the top K entities (highest scores first for DESCENDING ranking).
     *
     * @param leaderboardId the leaderboard ID
     * @param limit         max number of entries
     * @param ascending     true for ascending ranking (lowest score = rank 1)
     * @return ordered set of entityId:score tuples
     */
    public List<TypedTuple<String>> getTopK(String leaderboardId, long limit, boolean ascending) {
        String key = RedisKeyBuilder.leaderboardKey(leaderboardId);
        if (ascending) {
            // ASCENDING: lowest score first → ZRANGE
            Set<TypedTuple<String>> tuples = redisTemplate.opsForZSet().rangeWithScores(key, 0, limit - 1);
            return tuples != null ? List.copyOf(tuples) : List.of();
        } else {
            // DESCENDING: highest score first → ZREVRANGE
            Set<TypedTuple<String>> tuples = redisTemplate.opsForZSet().reverseRangeWithScores(key, 0, limit - 1);
            return tuples != null ? List.copyOf(tuples) : List.of();
        }
    }

    /**
     * Returns the rank of an entity (0-based for DESCENDING, 1-based for ASCENDING).
     *
     * @return the rank (0-based), or null if the entity is not found
     */
    public Long getRank(String leaderboardId, String entityId, boolean ascending) {
        String key = RedisKeyBuilder.leaderboardKey(leaderboardId);
        if (ascending) {
            return redisTemplate.opsForZSet().rank(key, entityId);
        } else {
            return redisTemplate.opsForZSet().reverseRank(key, entityId);
        }
    }

    /**
     * Returns the score of an entity.
     *
     * @return the score, or null if the entity is not found
     */
    public Double getScore(String leaderboardId, String entityId) {
        String key = RedisKeyBuilder.leaderboardKey(leaderboardId);
        return redisTemplate.opsForZSet().score(key, entityId);
    }

    /**
     * Returns the "around me" window — the entity plus its neighbors above and below.
     *
     * @param leaderboardId the leaderboard ID
     * @param entityId      the target entity
     * @param radius        number of entries above and below
     * @param ascending     true for ascending ranking
     * @return ordered set of entityId:score tuples
     */
    public List<TypedTuple<String>> getAroundMe(String leaderboardId, String entityId, long radius, boolean ascending) {
        String key = RedisKeyBuilder.leaderboardKey(leaderboardId);

        Long rank = ascending
                ? redisTemplate.opsForZSet().rank(key, entityId)
                : redisTemplate.opsForZSet().reverseRank(key, entityId);

        if (rank == null) {
            return List.of();
        }

        long start = Math.max(0, rank - radius);
        long end = rank + radius;

        Set<TypedTuple<String>> tuples;
        if (ascending) {
            tuples = redisTemplate.opsForZSet().rangeWithScores(key, start, end);
        } else {
            tuples = redisTemplate.opsForZSet().reverseRangeWithScores(key, start, end);
        }

        return tuples != null ? List.copyOf(tuples) : List.of();
    }

    /**
     * Checks if a leaderboard key exists in Redis.
     */
    public boolean leaderboardExists(String leaderboardId) {
        String key = RedisKeyBuilder.leaderboardKey(leaderboardId);
        Boolean exists = redisTemplate.hasKey(key);
        return Boolean.TRUE.equals(exists);
    }
}