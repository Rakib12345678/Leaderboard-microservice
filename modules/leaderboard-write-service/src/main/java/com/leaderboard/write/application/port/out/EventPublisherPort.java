package com.leaderboard.write.application.port.out;

import com.leaderboard.event.LeaderboardEvent;

/**
 * Output port for publishing leaderboard events to the message broker.
 */
public interface EventPublisherPort {

    /**
     * Publishes a leaderboard event to Kafka.
     *
     * @param event the event to publish
     */
    void publish(LeaderboardEvent event);
}