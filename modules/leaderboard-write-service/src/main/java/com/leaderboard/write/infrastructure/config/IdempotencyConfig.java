package com.leaderboard.write.infrastructure.config;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.leaderboard.common.constant.ApiConstants;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Configures an in-memory Caffeine cache for idempotency key tracking.
 */
@Configuration
public class IdempotencyConfig {

    @Value("${leaderboard.idempotency.cache.max-size:100000}")
    private int maxSize;

    @Value("${leaderboard.idempotency.cache.ttl-hours:24}")
    private long ttlHours;

    @Bean
    public Cache<String, Boolean> idempotencyCache() {
        return Caffeine.newBuilder()
                .maximumSize(maxSize)
                .expireAfterWrite(Duration.ofHours(ttlHours))
                .build();
    }
}