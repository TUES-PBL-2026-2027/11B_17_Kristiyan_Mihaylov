package com.trustage.notification.event;

import com.trustage.notification.config.KafkaConfig;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.TopicPartition;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.ConsumerRecordRecoverer;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Component
public class DeadLetterRecoverer implements ConsumerRecordRecoverer {
    private static final int ANY_PARTITION = -1;

    private final DeadLetterPublishingRecoverer publisher;
    private final JsonMapper jsonMapper;

    DeadLetterRecoverer(KafkaTemplate<?, ?> kafkaTemplate, JsonMapper jsonMapper) {
        this.publisher = new DeadLetterPublishingRecoverer(kafkaTemplate,
                (message, ex) -> new TopicPartition(KafkaConfig.DEAD_LETTER_TOPIC, ANY_PARTITION));
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void accept(ConsumerRecord<?, ?> message, Exception ex) {
        JsonNode event = read(message.value());
        log.error("Sending event {} of type {} from offset {} to {}: {}",
                event.path("eventId").asString("unknown"),
                event.path("type").asString("unknown"),
                message.offset(),
                KafkaConfig.DEAD_LETTER_TOPIC,
                NestedExceptionUtils.getMostSpecificCause(ex).getMessage());
        publisher.accept(message, ex);
    }

    private JsonNode read(Object value) {
        try {
            return jsonMapper.readTree(String.valueOf(value));
        } catch (JacksonException ex) {
            return jsonMapper.missingNode();
        }
    }
}
