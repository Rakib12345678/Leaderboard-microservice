package com.leaderboard.common.util;

import com.leaderboard.common.constant.ApiConstants;

/**
 * Utility for building standardized Redis keys.
 */
public final class RedisKeyBuilder {

    private RedisKeyBuilder() {
        throw new UnsupportedOperationException("Utility class - do not instantiate");
    }

    /**
     * Builds the sorted set key for a leaderboard.
     * <p>Example: {@code leaderboard:quiz-weekly}</p>
     */
    public static String leaderboardKey(String leaderboardId) {
        return ApiConstants.REDIS_KEY_PREFIX + ":" + leaderboardId;
    }

    /**
     * Builds the idempotency key for a processed event.
     * <p>Example: {@code idempotency:leaderboard:quiz-weekly:event:abc-123}</p>
     */
    public static String idempotencyKey(String leaderboardId, String eventId) {
        return ApiConstants.REDIS_IDEMPOTENCY_PREFIX + ":" + ApiConstants.REDIS_KEY_PREFIX
                + ":" + leaderboardId + ":event:" + eventId;
    }

    /**
     * Builds the cache key for a leaderboard definition.
     * <p>Example: {@code definition:leaderboard:quiz-weekly}</p>
     */
    public static String definitionCacheKey(String leaderboardId) {
        return ApiConstants.REDIS_DEFINITION_CACHE_PREFIX + ":" + ApiConstants.REDIS_KEY_PREFIX
                + ":" + leaderboardId;
    }
}