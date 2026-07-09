package com.leaderboard.common.constant;

/**
 * Centralized API constants used across all services.
 */
public final class ApiConstants {

    private ApiConstants() {
        throw new UnsupportedOperationException("Utility class - do not instantiate");
    }

    // API base paths
    public static final String API_V1 = "/api/v1";
    public static final String LEADERBOARDS = "/leaderboards";

    // Full paths
    public static final String CREATE_LEADERBOARD = API_V1 + LEADERBOARDS;
    public static final String SUBMIT_SCORE = API_V1 + LEADERBOARDS + "/{leaderboardId}/scores";
    public static final String RESET_LEADERBOARD = API_V1 + LEADERBOARDS + "/{leaderboardId}/reset";
    public static final String GET_TOP_K = API_V1 + LEADERBOARDS + "/{leaderboardId}/top";
    public static final String GET_RANK = API_V1 + LEADERBOARDS + "/{leaderboardId}/rank/{entityId}";
    public static final String GET_SCORE = API_V1 + LEADERBOARDS + "/{leaderboardId}/score/{entityId}";
    public static final String GET_AROUND_ME = API_V1 + LEADERBOARDS + "/{leaderboardId}/around/{entityId}";

    // WebSocket
    public static final String WS_ENDPOINT = "/ws/leaderboard";
    public static final String WS_TOPIC_PREFIX = "/topic/leaderboard";

    // Headers
    public static final String IDEMPOTENCY_KEY_HEADER = "X-Idempotency-Key";
    public static final String TRACE_ID_HEADER = "X-Trace-Id";

    // Kafka
    public static final String KAFKA_TOPIC_LEADERBOARD_EVENTS = "leaderboard-events";
    public static final String KAFKA_TOPIC_DEAD_LETTER = "leaderboard-events-dlt";
    public static final String KAFKA_EVENT_TYPE_HEADER = "eventType";
    public static final String KAFKA_MESSAGE_KEY_HEADER = "messageKey";

    // Redis
    public static final String REDIS_KEY_PREFIX = "leaderboard";
    public static final String REDIS_IDEMPOTENCY_PREFIX = "idempotency";
    public static final String REDIS_DEFINITION_CACHE_PREFIX = "definition";

    // Defaults
    public static final int DEFAULT_TOP_K_LIMIT = 10;
    public static final int MAX_TOP_K_LIMIT = 100;
    public static final int DEFAULT_AROUND_ME_RADIUS = 5;
    public static final int MAX_AROUND_ME_RADIUS = 50;
    public static final long IDEMPOTENCY_TTL_HOURS = 24;
    public static final int KAFKA_RETRY_MAX_ATTEMPTS = 3;
    public static final long KAFKA_RETRY_BACKOFF_MS = 2000;
}