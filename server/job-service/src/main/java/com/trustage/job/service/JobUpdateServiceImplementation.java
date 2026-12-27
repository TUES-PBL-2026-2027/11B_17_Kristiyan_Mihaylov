package com.trustage.job.service;

import com.trustage.job.dto.request.CreateJobUpdateRequest;
import com.trustage.job.dto.response.JobUpdateResponse;
import com.trustage.job.entity.Job;
import com.trustage.job.entity.JobUpdate;
import com.trustage.job.exception.JobNotActiveException;
import com.trustage.job.repository.JobUpdateRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.util.List;

@Service
public class JobUpdateServiceImplementation implements JobUpdateService{
    private final JobUpdateRepository jobUpdateRepository;
    private final JobAccess jobAccess;

    public JobUpdateServiceImplementation(JobUpdateRepository jobUpdateRepository, JobAccess jobAccess) {
        this.jobUpdateRepository = jobUpdateRepository;
        this.jobAccess = jobAccess;
    }

    @Override
    @Transactional
    public JobUpdateResponse create(Long userId, Long jobId, CreateJobUpdateRequest request) {
        JobUpdate update = new JobUpdate();
        Job job = this.jobAccess.findVisibleJob(userId, jobId);

        if (!this.jobAccess.canWorkOn(userId, job)) {
            throw new AccessDeniedException("Only the company can post updates");
        }

        if (!job.getJobStatus().isActive()) {
            throw new JobNotActiveException(jobId);
        }

        update.setJob(job);
        update.setComment(request.comment());
        update.setAuthorId(userId);
        JobUpdate saved = this.jobUpdateRepository.save(update);
        return JobUpdateResponse.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<JobUpdateResponse> getByJob(Long userId, Long jobId) {
        this.jobAccess.findVisibleJob(userId, jobId);
        return this.jobUpdateRepository.findAllByJobIdOrderByCreatedAtDesc(jobId)
                .stream()
                .map(JobUpdateResponse::from)
                .toList();
    }
}
