package com.trustage.job.dto.response;

import com.trustage.job.entity.JobRequest;
import com.trustage.job.entity.enums.JobRequestStatus;
import com.trustage.job.entity.enums.ServiceType;

import java.time.Instant;
import java.time.LocalDate;

public record JobRequestResponse(Long id,
                                 Long clientId,
                                 String clientName,
                                 String clientPhone,
                                 Long companyId,
                                 Long workerId,
                                 Instant inspectionAt,
                                 String title,
                                 String description,
                                 ServiceType serviceType,
                                 String city,
                                 String address,
                                 JobRequestStatus status,
                                 LocalDate desiredDeadline,
                                 Instant createdAt) {

    public static JobRequestResponse from(JobRequest jobRequest) {
        return new JobRequestResponse(
                jobRequest.getId(),
                jobRequest.getClientId(),
                jobRequest.getClientName(),
                jobRequest.getClientPhone(),
                jobRequest.getCompanyId(),
                jobRequest.getWorkerId(),
                jobRequest.getInspectionAt(),
                jobRequest.getTitle(),
                jobRequest.getDescription(),
                jobRequest.getServiceType(),
                jobRequest.getCity(),
                jobRequest.getAddress(),
                jobRequest.getJobRequestStatus(),
                jobRequest.getDesiredDeadline(),
                jobRequest.getCreatedAt()
        );
    }
}
