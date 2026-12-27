package com.trustage.feedback.client;

import java.util.Optional;

public interface JobClient {
    Optional<JobInfo> findJob(Long jobId);
}
