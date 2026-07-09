package com.leaderboard.read.application.service;

import com.leaderboard.common.dto.AroundMeResponse;
import com.leaderboard.common.dto.LeaderboardEntryDto;
import com.leaderboard.common.dto.RankResponse;
import com.leaderboard.read.infrastructure.redis.RedisLeaderboardReadRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.ZSetOperations.TypedTuple;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class LeaderboardQueryService {

    private static final Logger log = LoggerFactory.getLogger(LeaderboardQueryService.class);
    private static final boolean DEFAULT_ASCENDING = false; // Default: DESCENDING (higher = better)

    private final RedisLeaderboardReadRepository redisReadRepository;

    public LeaderboardQueryService(RedisLeaderboardReadRepository redisReadRepository) {
        this.redisReadRepository = redisReadRepository;
    }

    public List<LeaderboardEntryDto> getTopK(String leaderboardId, int limit) {
        List<TypedTuple<String>> tuples = redisReadRepository.getTopK(leaderboardId, limit, DEFAULT_ASCENDING);

        List<LeaderboardEntryDto> entries = new ArrayList<>();
        int rank = 1;
        for (TypedTuple<String> tuple : tuples) {
            if (tuple.getValue() != null && tuple.getScore() != null) {
                entries.add(new LeaderboardEntryDto(rank++, tuple.getValue(), tuple.getScore().longValue()));
            }
        }
        return entries;
    }

    public RankResponse getRank(String leaderboardId, String entityId) {
        Long rank = redisReadRepository.getRank(leaderboardId, entityId, DEFAULT_ASCENDING);
        Double score = redisReadRepository.getScore(leaderboardId, entityId);

        if (rank == null) {
            return new RankResponse(leaderboardId, entityId, null, null);
        }

        return new RankResponse(
                leaderboardId,
                entityId,
                rank + 1, // 1-based rank
                score != null ? score.longValue() : null
        );
    }

    public RankResponse getScore(String leaderboardId, String entityId) {
        Double score = redisReadRepository.getScore(leaderboardId, entityId);

        return new RankResponse(
                leaderboardId,
                entityId,
                null,
                score != null ? score.longValue() : null
        );
    }

    public AroundMeResponse getAroundMe(String leaderboardId, String entityId, int radius) {
        Long rank = redisReadRepository.getRank(leaderboardId, entityId, DEFAULT_ASCENDING);
        Double score = redisReadRepository.getScore(leaderboardId, entityId);

        if (rank == null) {
            return new AroundMeResponse(leaderboardId, entityId, null, null, List.of());
        }

        List<TypedTuple<String>> tuples = redisReadRepository.getAroundMe(
                leaderboardId, entityId, radius, DEFAULT_ASCENDING);

        List<LeaderboardEntryDto> entries = new ArrayList<>();
        long startRank = Math.max(0, rank - radius);
        int currentRank = (int) startRank + 1;

        for (TypedTuple<String> tuple : tuples) {
            if (tuple.getValue() != null && tuple.getScore() != null) {
                entries.add(new LeaderboardEntryDto(currentRank++, tuple.getValue(), tuple.getScore().longValue()));
            }
        }

        return new AroundMeResponse(
                leaderboardId,
                entityId,
                rank + 1, // 1-based
                score != null ? score.longValue() : null,
                entries
        );
    }
}