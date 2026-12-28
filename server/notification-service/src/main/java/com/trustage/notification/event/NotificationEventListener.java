package com.trustage.notification.event;

import com.trustage.notification.config.KafkaConfig;
import com.trustage.notification.service.NotificationService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class NotificationEventListener {
    private static final String UNIQUE_CONSTRAINT = "uq_notifications_event_id_user_id";

    private final NotificationService notificationService;

    NotificationEventListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = KafkaConfig.NOTIFICATIONS_TOPIC)
    public void onEvent(@Payload @Valid NotificationEvent event) {
        try {
            notificationService.create(event);
        } catch (DataIntegrityViolationException ex) {
            if (!isDuplicate(ex)) {
                throw ex;
            }
            log.debug("Event {} was already processed", event.eventId());
        }
    }

    private boolean isDuplicate(DataIntegrityViolationException ex) {
        return ex.getCause() instanceof ConstraintViolationException violation
                && UNIQUE_CONSTRAINT.equals(violation.getConstraintName());
    }
}
