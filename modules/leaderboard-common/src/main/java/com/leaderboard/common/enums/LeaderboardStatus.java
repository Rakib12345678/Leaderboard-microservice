package com.leaderboard.common.enums;

/**
 * Represents the lifecycle status of a leaderboard.
 *
 * <p><b>ACTIVE</b> — Accepting score updates and serving reads.</p>
 * <p><b>PAUSED</b> — Score updates are rejected, reads still served.</p>
 * <p><b>ARCHIVED</b> — No updates, read-only historical data.</p>
 */
public enum LeaderboardStatus {

    ACTIVE,
    PAUSED,
    ARCHIVED
}