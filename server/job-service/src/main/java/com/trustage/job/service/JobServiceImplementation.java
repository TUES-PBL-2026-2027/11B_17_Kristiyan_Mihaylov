package com.trustage.job.service;

import com.trustage.job.dto.request.UpdateJobStatusRequest;
import com.trustage.job.dto.response.JobResponse;
import com.trustage.job.entity.Job;
import com.trustage.job.entity.enums.JobStatus;
import com.trustage.job.event.JobEventPublisher;
import com.trustage.job.event.JobEventType;
import com.trustage.job.exception.InvalidJobStatusException;
import com.trustage.job.repository.JobRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class JobServiceImplementation implements JobService {
    private final JobRepository jobRepository;
    private final JobAccess jobAccess;
    private final CompanyAccess companyAccess;
    private final JobEventPublisher jobEventPublisher;

    JobServiceImplementation(JobRepository jobRepository,
                             JobAccess jobAccess,
                             CompanyAccess companyAccess,
                             JobEventPublisher jobEventPublisher) {
        this.jobRepository = jobRepository;
        this.jobAccess = jobAccess;
        this.companyAccess = companyAccess;
        this.jobEventPublisher = jobEventPublisher;
    }

    @Override
    @Transactional(readOnly = true)
    public List<JobResponse> getMine(Long clientId) {
        return jobRepository.findAllByClientId(clientId)
                .stream()
                .map(JobResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<JobResponse> getByCompany(Long userId, Long companyId) {
        companyAccess.requireCanManage(userId, companyId);
        return jobRepository.findAllByCompanyId(companyId)
                .stream()
                .map(JobResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public JobResponse getById(Long userId, Long jobId) {
        return JobResponse.from(jobAccess.findVisibleJob(userId, jobId));
    }

    @Override
    @Transactional
    public JobResponse updateStatus(Long userId, Long jobId, UpdateJobStatusRequest request) {
        Job job = jobAccess.findVisibleJob(userId, jobId);
        JobStatus current = job.getJobStatus();
        JobStatus next = request.status();

        if (!isAllowed(userId, job, next)) {
            throw new AccessDeniedException("You cannot change the job status to " + next);
        }

        if (!current.canChangeTo(next)) {
            throw new InvalidJobStatusException(current, next);
        }

        job.setJobStatus(next);

        if (next == JobStatus.IN_PROGRESS) {
            Instant now = Instant.now();
            job.setStartedAt(now);
            job.setNextUpdateDue(now.plus(Duration.ofDays(job.getOffer().getUpdateIntervalDays())));
        }

        if (next == JobStatus.COMPLETED) {
            job.setCompletedAt(Instant.now());
        }

        jobEventPublisher.publish(JobEventType.JOB_STATUS_CHANGED, job);
        return JobResponse.from(job);
    }

    private boolean isAllowed(Long userId, Job job, JobStatus next) {

        if (next == JobStatus.CANCELLED) {
            boolean clientCanCancel = jobAccess.isClient(userId, job) && job.getJobStatus() == JobStatus.SCHEDULED;
            return clientCanCancel || jobAccess.canManage(userId, job);
        }

        return jobAccess.canWorkOn(userId, job);
    }
}
