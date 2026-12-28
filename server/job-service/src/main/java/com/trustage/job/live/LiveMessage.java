package com.trustage.job.live;

import com.trustage.job.event.JobEvent;

public record LiveMessage(String type, Long jobRequestId, Long jobId) {
    static final LiveMessage CONNECTED = new LiveMessage("CONNECTED", null, null);

    static LiveMessage from(JobEvent event) {
        return new LiveMessage(event.type().name(), event.jobRequestId(), event.jobId());
    }
}
