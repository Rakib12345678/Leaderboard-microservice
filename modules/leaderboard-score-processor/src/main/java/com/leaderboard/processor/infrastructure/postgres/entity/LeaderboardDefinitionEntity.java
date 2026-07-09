package com.leaderboard.processor.infrastructure.postgres.entity;

import com.leaderboard.common.enums.LeaderboardStatus;
import com.leaderboard.common.enums.RankingType;
import com.leaderboard.common.enums.ResetPolicy;
import com.leaderboard.common.enums.UpdateMode;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "leaderboard_definition")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LeaderboardDefinitionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "leaderboard_id", nullable = false, unique = true, length = 100)
    private String leaderboardId;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(name = "entity_type", nullable = false, length = 100)
    private String entityType;

    @Enumerated(EnumType.STRING)
    @Column(name = "ranking_type", nullable = false, length = 20)
    private RankingType rankingType;

    @Enumerated(EnumType.STRING)
    @Column(name = "update_mode", nullable = false, length = 20)
    private UpdateMode updateMode;

    @Enumerated(EnumType.STRING)
    @Column(name = "reset_policy", nullable = false, length = 20)
    private ResetPolicy resetPolicy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LeaderboardStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
        if (updatedAt == null) updatedAt = Instant.now();
        if (status == null) status = LeaderboardStatus.ACTIVE;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}