package com.leaderboard.common.enums;

/**
 * Defines the score update mode for a leaderboard.
 *
 * <p><b>SET</b> — Overwrites the existing score with the new value.</p>
 * <p><b>INCREMENT</b> — Adds the given delta to the current score.</p>
 * <p><b>DECREMENT</b> — Subtracts the given delta from the current score.</p>
 */
public enum UpdateMode {

    SET,
    INCREMENT,
    DECREMENT
}