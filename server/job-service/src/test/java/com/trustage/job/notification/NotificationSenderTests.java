package com.trustage.job.notification;

import com.trustage.job.TestcontainersConfiguration;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.kafka.KafkaContainer;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class NotificationSenderTests {
    private static final UUID EVENT_ID = UUID.fromString("7b1f6f0e-3c55-4d7a-9f0e-2f7a4a5d9c11");
    private static final Instant OCCURRED_AT = Instant.parse("2026-12-28T10:15:30Z");

    @Autowired
    private ApplicationEventPublisher eventPublisher;
    @Autowired
    private TransactionTemplate transactionTemplate;
    @Autowired
    private KafkaContainer kafka;

    @Test
    void onlyCommittedChangesReachKafka() {
        transactionTemplate.executeWithoutResult(status -> {
            eventPublisher.publishEvent(event(1L));
            status.setRollbackOnly();
        });
        transactionTemplate.executeWithoutResult(status -> eventPublisher.publishEvent(event(12L)));

        Map<String, Object> properties = Map.of(
                "bootstrap.servers", kafka.getBootstrapServers(),
                "group.id", "notification-sender-tests",
                "auto.offset.reset", "earliest");
        try (Consumer<String, String> consumer = new DefaultKafkaConsumerFactory<>(
                properties, new StringDeserializer(), new StringDeserializer()).createConsumer()) {
            consumer.subscribe(List.of(NotificationSender.TOPIC));
            Iterable<ConsumerRecord<String, String>> records =
                    KafkaTestUtils.getRecords(consumer, Duration.ofSeconds(30)).records(NotificationSender.TOPIC);

            assertThat(records).filteredOn(record -> Set.of("1", "12").contains(record.key()))
                    .singleElement()
                    .satisfies(record -> assertThat(record.value()).isEqualTo("""
                            {"eventId":"7b1f6f0e-3c55-4d7a-9f0e-2f7a4a5d9c11","occurredAt":"2026-12-28T10:15:30Z",\
                            "type":"OFFER_RECEIVED","jobRequestId":12,"jobId":null,"recipientIds":[5]}"""));
        }
    }

    private NotificationEvent event(long jobRequestId) {
        return new NotificationEvent(
                EVENT_ID, OCCURRED_AT, NotificationType.OFFER_RECEIVED, jobRequestId, null, Set.of(5L));
    }
}
