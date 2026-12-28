package com.trustage.notification.event;

import com.trustage.notification.entity.enums.NotificationType;

import java.util.Set;

public record NotificationEvent(NotificationType type,
                                Long jobRequestId,
                                Long jobId,
                                Set<Long> recipientIds) {
}
