package com.trustage.job.notification;

import java.util.Set;

public record NotificationEvent(NotificationType type,
                                Long jobRequestId,
                                Long jobId,
                                Set<Long> recipientIds) {
}
