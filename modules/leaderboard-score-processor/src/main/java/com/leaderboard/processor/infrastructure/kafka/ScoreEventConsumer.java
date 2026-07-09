package com.leaderboard.processor.infrastructure.kafka;

import com.leaderboard.common.constant.ApiConstants;
import com.leaderboard.event.LeaderboardCreatedEvent;
import com.leaderboard.event.LeaderboardResetEvent;
import com.leaderboard.event.ScoreUpdatedEvent;
import com.leaderboard.processor.application.service.EventProcessorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
public class ScoreEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(ScoreEventConsumer.class);

    private final EventProcessorService eventProcessorService;

    public ScoreEventConsumer(EventProcessorService eventProcessorService) {
        this.eventProcessorService = eventProcessorService;
    }

    @KafkaListener(
            topics = ApiConstants.KAFKA_TOPIC_LEADERBOARD_EVENTS,
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(
            @Payload Object event,
            @Header(KafkaHeaders.RECEIVED_KEY) String key,
            @Header(name = ApiConstants.KAFKA_EVENT_TYPE_HEADER, required = false) String eventTypeHeader,
            Acknowledgment acknowledgment) {

        log.info("Received event: type={} key={}", eventTypeHeader, key);

        try {
            switch (event) {
                case ScoreUpdatedEvent scoreEvent -> {
                    eventProcessorService.processScoreUpdate(scoreEvent);
                }
                case LeaderboardCreatedEvent createdEvent -> {
                    eventProcessorService.processLeaderboardCreated(createdEvent);
                }
                case LeaderboardResetEvent resetEvent -> {
                    eventProcessorService.processLeaderboardReset(resetEvent);
                }
                default -> {
                    log.warn("Unknown event type: {}", event.getClass().getName());
                }
            }
            acknowledgment.acknowledge();
        } catch (Exception e) {
            log.error("Error processing event: type={} key={} error={}",
                    eventTypeHeader, key, e.getMessage(), e);
            throw e; // Re-throw to trigger retry/DLT
        }
    }
}