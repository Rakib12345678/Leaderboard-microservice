package com.leaderboard.read.infrastructure.websocket;

import com.leaderboard.common.constant.ApiConstants;
import com.leaderboard.common.dto.LeaderboardEntryDto;
import com.leaderboard.read.infrastructure.redis.RedisLeaderboardReadRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.ZSetOperations.TypedTuple;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Scheduler that periodically polls Redis for top-K changes and broadcasts
 * via WebSocket to subscribed clients.
 */
@Component
@EnableScheduling
public class LeaderboardBroadcastScheduler {

    private static final Logger log = LoggerFactory.getLogger(LeaderboardBroadcastScheduler.class);
    private static final int BROADCAST_TOP_K = 10;

    private final SimpMessagingTemplate messagingTemplate;
    private final RedisLeaderboardReadRepository redisReadRepository;

    // Track last known top-K snapshot per leaderboard to detect changes
    private final Map<String, String> lastSnapshot = new ConcurrentHashMap<>();

    public LeaderboardBroadcastScheduler(SimpMessagingTemplate messagingTemplate,
                                          RedisLeaderboardReadRepository redisReadRepository) {
        this.messagingTemplate = messagingTemplate;
        this.redisReadRepository = redisReadRepository;
    }

    @Scheduled(fixedDelayString = "${leaderboard.websocket.broadcast-interval-ms:2000}")
    public void broadcastTopKChanges() {
        // In a production system, you'd track which leaderboards are "active" (have subscribers)
        // For now, we scan the known leaderboards from the lastSnapshot map
        Set<String> knownLeaderboards = Set.copyOf(lastSnapshot.keySet());

        if (knownLeaderboards.isEmpty()) {
            return;
        }

        for (String leaderboardId : knownLeaderboards) {
            try {
                List<TypedTuple<String>> tuples = redisReadRepository.getTopK(leaderboardId, BROADCAST_TOP_K, false);
                List<LeaderboardEntryDto> entries = new ArrayList<>();
                int rank = 1;
                for (TypedTuple<String> tuple : tuples) {
                    if (tuple.getValue() != null && tuple.getScore() != null) {
                        entries.add(new LeaderboardEntryDto(rank++, tuple.getValue(), tuple.getScore().longValue()));
                    }
                }

                String snapshot = entries.toString();
                String previous = lastSnapshot.get(leaderboardId);

                if (!snapshot.equals(previous)) {
                    lastSnapshot.put(leaderboardId, snapshot);
                    String destination = ApiConstants.WS_TOPIC_PREFIX + "/" + leaderboardId;
                    messagingTemplate.convertAndSend(destination, entries);
                    log.debug("Broadcast leaderboard update: leaderboardId={} entries={}", leaderboardId, entries.size());
                }
            } catch (Exception e) {
                log.warn("Failed to broadcast for leaderboardId={}: {}", leaderboardId, e.getMessage());
            }
        }
    }

    /**
     * Registers a leaderboard for WebSocket broadcast tracking.
     * Should be called when a client subscribes to a topic or when a leaderboard is first queried.
     */
    public void registerLeaderboard(String leaderboardId) {
        lastSnapshot.putIfAbsent(leaderboardId, "");
    }
}