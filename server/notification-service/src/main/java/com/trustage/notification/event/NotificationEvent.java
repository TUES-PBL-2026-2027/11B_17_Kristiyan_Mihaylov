package com.trustage.notification.event;

import com.trustage.notification.entity.enums.NotificationType;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record NotificationEvent(UUID eventId,
                                Instant occurredAt,
                                NotificationType type,
                                Long jobRequestId,
                                Long jobId,
                                Set<Long> recipientIds) {
}
