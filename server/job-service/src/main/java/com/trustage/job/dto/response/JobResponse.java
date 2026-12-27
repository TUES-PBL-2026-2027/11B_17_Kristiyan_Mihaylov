package com.trustage.job.dto.response;

import com.trustage.job.entity.Job;
import com.trustage.job.entity.JobRequest;
import com.trustage.job.entity.Offer;
import com.trustage.job.entity.enums.JobStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record JobResponse(Long id,
                          Long jobRequestId,
                          Long offerId,
                          Long clientId,
                          String clientName,
                          String clientPhone,
                          Long companyId,
                          String title,
                          String city,
                          String address,
                          BigDecimal price,
                          LocalDate deadline,
                          JobStatus status,
                          Integer updateIntervalDays,
                          Instant nextUpdateDue,
                          Instant startedAt,
                          Instant completedAt,
                          Instant createdAt) {

    public static JobResponse from(Job job) {
        Offer offer = job.getOffer();
        JobRequest jobRequest = offer.getJobRequest();
        return new JobResponse(
                job.getId(),
                jobRequest.getId(),
                offer.getId(),
                job.getClientId(),
                jobRequest.getClientName(),
                jobRequest.getClientPhone(),
                job.getCompanyId(),
                jobRequest.getTitle(),
                jobRequest.getCity(),
                jobRequest.getAddress(),
                offer.getPrice(),
                offer.getDeadline(),
                job.getJobStatus(),
                offer.getUpdateIntervalDays(),
                job.getNextUpdateDue(),
                job.getStartedAt(),
                job.getCompletedAt(),
                job.getCreatedAt()
        );
    }
}
