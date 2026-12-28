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
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class NotificationSenderTests {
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
                    .satisfies(record -> assertThat(record.value()).isEqualTo(
                            "{\"type\":\"OFFER_RECEIVED\",\"jobRequestId\":12,\"jobId\":null,\"recipientIds\":[5]}"));
        }
    }

    private NotificationEvent event(long jobRequestId) {
        return new NotificationEvent(NotificationType.OFFER_RECEIVED, jobRequestId, null, Set.of(5L));
    }
}
