package com.leaderboard.processor.infrastructure.postgres.repository;

import com.leaderboard.processor.infrastructure.postgres.entity.LeaderboardDefinitionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface JpaLeaderboardDefinitionRepository extends JpaRepository<LeaderboardDefinitionEntity, Long> {

    Optional<LeaderboardDefinitionEntity> findByLeaderboardId(String leaderboardId);

    boolean existsByLeaderboardId(String leaderboardId);
}