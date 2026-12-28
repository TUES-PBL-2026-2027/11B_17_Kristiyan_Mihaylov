package com.trustage.notification.event;

import com.trustage.notification.entity.enums.NotificationType;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record NotificationEvent(@NotNull UUID eventId,
                                Instant occurredAt,
                                @NotNull NotificationType type,
                                Long jobRequestId,
                                Long jobId,
                                @NotNull Set<@NotNull Long> recipientIds) {
}
