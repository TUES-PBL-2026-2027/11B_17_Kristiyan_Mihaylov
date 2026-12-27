package com.trustage.feedback.client;

public record JobInfo(Long id, Long clientId, Long companyId, JobStatus status) {
}
