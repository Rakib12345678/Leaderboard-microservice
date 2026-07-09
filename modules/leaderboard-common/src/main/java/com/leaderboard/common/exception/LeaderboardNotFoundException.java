package com.leaderboard.common.exception;

/**
 * Thrown when a leaderboard is not found in the system.
 */
public class LeaderboardNotFoundException extends RuntimeException {

    private final String leaderboardId;

    public LeaderboardNotFoundException(String leaderboardId) {
        super("Leaderboard not found: " + leaderboardId);
        this.leaderboardId = leaderboardId;
    }

    public LeaderboardNotFoundException(String leaderboardId, String message) {
        super(message);
        this.leaderboardId = leaderboardId;
    }

    public String getLeaderboardId() {
        return leaderboardId;
    }
}