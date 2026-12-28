package com.trustage.job.event;

import java.util.Set;

public record JobEvent(JobEventType type, Long jobRequestId, Long jobId, Long companyId, Set<Long> userIds) {
}
