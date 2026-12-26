package com.trustage.job.service;

import com.trustage.job.dto.request.AssignWorkerRequest;
import com.trustage.job.dto.response.JobAssignmentResponse;
import com.trustage.job.dto.response.JobResponse;

import java.util.List;

public interface JobAssignmentService {
    JobAssignmentResponse assign(Long userId, Long jobId, AssignWorkerRequest request);

    void remove(Long userId, Long jobId, Long workerId);

    List<JobAssignmentResponse> getByJob(Long userId, Long jobId);

    List<JobResponse> getMyJobs(Long workerId);
}
