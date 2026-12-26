package com.trustage.job.service;

import com.trustage.job.dto.request.UpdateJobStatusRequest;
import com.trustage.job.dto.response.JobResponse;

import java.util.List;

public interface JobService {
    List<JobResponse> getMine(Long clientId);

    List<JobResponse> getByCompany(Long userId, Long companyId);

    JobResponse getById(Long userId, Long jobId);

    JobResponse updateStatus(Long userId, Long jobId, UpdateJobStatusRequest request);
}
