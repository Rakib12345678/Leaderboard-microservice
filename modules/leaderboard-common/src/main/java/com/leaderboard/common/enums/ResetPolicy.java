package com.leaderboard.common.enums;

/**
 * Defines when a leaderboard's scores are automatically reset.
 *
 * <p><b>NONE</b> — Never reset. Scores accumulate indefinitely.</p>
 * <p><b>DAILY</b> — Reset at midnight UTC every day.</p>
 * <p><b>WEEKLY</b> — Reset at midnight UTC every Monday.</p>
 * <p><b>MONTHLY</b> — Reset at midnight UTC on the first of every month.</p>
 */
public enum ResetPolicy {

    NONE,
    DAILY,
    WEEKLY,
    MONTHLY
}