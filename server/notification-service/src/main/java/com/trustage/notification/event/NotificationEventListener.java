package com.trustage.notification.event;

import com.trustage.notification.config.KafkaConfig;
import com.trustage.notification.service.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class NotificationEventListener {
    private final NotificationService notificationService;

    NotificationEventListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = KafkaConfig.NOTIFICATIONS_TOPIC)
    public void onEvent(NotificationEvent event) {
        notificationService.create(event);
    }
}
