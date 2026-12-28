package com.trustage.job.notification;

import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
public class NotificationSender {
    public static final String TOPIC = "notifications";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    NotificationSender(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Async
    @TransactionalEventListener
    public void send(NotificationEvent event) {
        kafkaTemplate.send(TOPIC, String.valueOf(event.jobRequestId()), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Event {} of type {} for request {} was not sent",
                                event.eventId(), event.type(), event.jobRequestId(), ex);
                    }
                });
    }
}
