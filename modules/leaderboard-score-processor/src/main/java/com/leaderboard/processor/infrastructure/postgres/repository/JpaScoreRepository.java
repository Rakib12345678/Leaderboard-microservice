package com.leaderboard.processor.infrastructure.postgres.repository;

import com.leaderboard.processor.infrastructure.postgres.entity.LeaderboardScoreEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface JpaScoreRepository extends JpaRepository<LeaderboardScoreEntity, LeaderboardScoreEntity.LeaderboardScoreId> {
}