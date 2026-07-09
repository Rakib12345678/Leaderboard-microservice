package com.leaderboard.processor.infrastructure.postgres.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "leaderboard_score")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@IdClass(LeaderboardScoreEntity.LeaderboardScoreId.class)
public class LeaderboardScoreEntity {

    @Id
    @Column(name = "leaderboard_id", nullable = false, length = 100)
    private String leaderboardId;

    @Id
    @Column(name = "entity_id", nullable = false, length = 100)
    private String entityId;

    @Column(nullable = false)
    private Long score;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        if (updatedAt == null) updatedAt = Instant.now();
        else updatedAt = Instant.now();
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LeaderboardScoreId implements Serializable {
        private String leaderboardId;
        private String entityId;

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof LeaderboardScoreId that)) return false;
            return Objects.equals(leaderboardId, that.leaderboardId)
                    && Objects.equals(entityId, that.entityId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(leaderboardId, entityId);
        }
    }
}