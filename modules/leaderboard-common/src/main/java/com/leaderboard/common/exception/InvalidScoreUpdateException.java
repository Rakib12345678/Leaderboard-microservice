package com.leaderboard.common.exception;

/**
 * Thrown when a score update request is invalid — for example, when the
 * requested update mode conflicts with the leaderboard's configured mode,
 * or when a score has an illegal value.
 */
public class InvalidScoreUpdateException extends RuntimeException {

    private final String leaderboardId;
    private final String entityId;

    public InvalidScoreUpdateException(String leaderboardId, String entityId, String message) {
        super(message);
        this.leaderboardId = leaderboardId;
        this.entityId = entityId;
    }

    public InvalidScoreUpdateException(String leaderboardId, String message) {
        super(message);
        this.leaderboardId = leaderboardId;
        this.entityId = null;
    }

    public String getLeaderboardId() {
        return leaderboardId;
    }

    public String getEntityId() {
        return entityId;
    }
}