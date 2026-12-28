package com.trustage.job.live;

import com.trustage.job.event.JobEvent;
import org.springframework.web.socket.WebSocketSession;

import java.util.Set;

record LiveConnection(WebSocketSession session, Long userId, Set<Long> managedCompanyIds) {

    boolean isInterestedIn(JobEvent event) {
        return event.userIds().contains(userId) || managedCompanyIds.contains(event.companyId());
    }
}
