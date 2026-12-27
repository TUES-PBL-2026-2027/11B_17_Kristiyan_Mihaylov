package com.trustage.job.service;

import com.trustage.job.dto.request.CreateJobUpdateRequest;
import com.trustage.job.dto.response.JobUpdateResponse;

import java.util.List;

public interface JobUpdateService {
    JobUpdateResponse create(Long userId, Long jobId, CreateJobUpdateRequest request);

    List<JobUpdateResponse> getByJob(Long userId, Long jobId);
}
