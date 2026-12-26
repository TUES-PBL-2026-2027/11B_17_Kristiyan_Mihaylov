package com.trustage.job.service;

import com.trustage.job.dto.request.CreateJobRequest;
import com.trustage.job.dto.response.AvailableCompanyResponse;
import com.trustage.job.dto.response.JobRequestResponse;
import com.trustage.job.entity.enums.ServiceType;

import java.time.Instant;
import java.util.List;

public interface JobRequestService {
    List<AvailableCompanyResponse> getAvailableCompanies(ServiceType serviceType, String city, Instant inspectionAt);

    JobRequestResponse create(Long clientId, CreateJobRequest request);

    List<JobRequestResponse> getMine(Long clientId);

    List<JobRequestResponse> getByCompany(Long userId, Long companyId);

    List<JobRequestResponse> getMyInspections(Long workerId);

    JobRequestResponse getById(Long userId, Long jobRequestId);

    void cancel(Long clientId, Long jobRequestId);

    void decline(Long userId, Long jobRequestId);
}
