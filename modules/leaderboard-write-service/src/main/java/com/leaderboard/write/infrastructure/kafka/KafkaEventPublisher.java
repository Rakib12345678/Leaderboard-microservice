package com.leaderboard.write.infrastructure.kafka;

import com.leaderboard.common.constant.ApiConstants;
import com.leaderboard.event.EventType;
import com.leaderboard.event.LeaderboardCreatedEvent;
import com.leaderboard.event.LeaderboardEvent;
import com.leaderboard.event.LeaderboardResetEvent;
import com.leaderboard.event.ScoreUpdatedEvent;
import com.leaderboard.write.application.port.out.EventPublisherPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.kafka.support.SendResult;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Component
public class KafkaEventPublisher implements EventPublisherPort {

    private static final Logger log = LoggerFactory.getLogger(KafkaEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public KafkaEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Override
    public void publish(LeaderboardEvent event) {
        String topic = ApiConstants.KAFKA_TOPIC_LEADERBOARD_EVENTS;
        String key = event.getLeaderboardId();

        var message = MessageBuilder
                .withPayload(event)
                .setHeader(KafkaHeaders.TOPIC, topic)
                .setHeader(KafkaHeaders.KEY, key)
                .setHeader(ApiConstants.KAFKA_EVENT_TYPE_HEADER, event.getEventType().name())
                .build();

        CompletableFuture<SendResult<String, Object>> future = kafkaTemplate.send(message);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish event type={} leaderboardId={} eventId={}: {}",
                        event.getEventType(), event.getLeaderboardId(), event.getEventId(), ex.getMessage(), ex);
            } else {
                log.info("Published event type={} leaderboardId={} eventId={} to topic={} partition={} offset={}",
                        event.getEventType(), event.getLeaderboardId(), event.getEventId(),
                        result.getRecordMetadata().topic(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            }
        });
    }
}