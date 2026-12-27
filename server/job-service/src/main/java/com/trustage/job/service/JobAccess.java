package com.trustage.job.service;

import com.trustage.job.client.CompanyClient;
import com.trustage.job.client.CompanyRole;
import com.trustage.job.entity.Job;
import com.trustage.job.exception.JobNotFoundException;
import com.trustage.job.repository.JobAssignmentRepository;
import com.trustage.job.repository.JobRepository;
import org.springframework.stereotype.Component;

@Component
public class JobAccess {
    private final JobRepository jobRepository;
    private final JobAssignmentRepository jobAssignmentRepository;
    private final CompanyAccess companyAccess;
    private final CompanyClient companyClient;

    JobAccess(JobRepository jobRepository,
              JobAssignmentRepository jobAssignmentRepository,
              CompanyAccess companyAccess,
              CompanyClient companyClient) {
        this.jobRepository = jobRepository;
        this.jobAssignmentRepository = jobAssignmentRepository;
        this.companyAccess = companyAccess;
        this.companyClient = companyClient;
    }

    public Job findVisibleJob(Long userId, Long jobId) {
        Job job = findJob(jobId);

        if (!isClient(userId, job) && !canWorkOn(userId, job)) {
            throw new JobNotFoundException(jobId);
        }

        return job;
    }

    public Job findManagedJob(Long userId, Long jobId) {
        Job job = findJob(jobId);
        companyAccess.requireCanManage(userId, job.getCompanyId());
        return job;
    }

    public boolean isClient(Long userId, Job job) {
        return job.getClientId().equals(userId);
    }

    public boolean canManage(Long userId, Job job) {
        return companyAccess.canManage(userId, job.getCompanyId());
    }

    public boolean canWorkOn(Long userId, Job job) {
        return companyClient.findRole(job.getCompanyId(), userId)
                .filter(role -> role != CompanyRole.WORKER
                        || jobAssignmentRepository.existsByJobIdAndWorkerId(job.getId(), userId))
                .isPresent();
    }

    private Job findJob(Long jobId) {
        return jobRepository.findById(jobId)
                .orElseThrow(() -> new JobNotFoundException(jobId));
    }
}
