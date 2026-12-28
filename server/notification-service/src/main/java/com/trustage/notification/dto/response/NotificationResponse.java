package com.trustage.notification.dto.response;

import com.trustage.notification.entity.Notification;
import com.trustage.notification.entity.enums.NotificationType;

import java.time.Instant;

public record NotificationResponse(Long id,
                                   NotificationType type,
                                   Long jobRequestId,
                                   Long jobId,
                                   boolean read,
                                   Instant createdAt) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getJobRequestId(),
                notification.getJobId(),
                notification.isRead(),
                notification.getCreatedAt()
        );
    }
}
