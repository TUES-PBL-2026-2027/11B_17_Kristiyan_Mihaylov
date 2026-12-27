package com.trustage.job.service.assignment;

import com.trustage.job.entity.Job;
import com.trustage.job.exception.WorkerAlreadyAssignedException;
import com.trustage.job.repository.JobAssignmentRepository;

public class WorkerIsNotAssignedRule extends AssignmentRule {
    private final JobAssignmentRepository jobAssignmentRepository;

    WorkerIsNotAssignedRule(JobAssignmentRepository jobAssignmentRepository) {
        this.jobAssignmentRepository = jobAssignmentRepository;
    }

    @Override
    protected void check(Job job, Long workerId) {
        if (jobAssignmentRepository.existsByJobIdAndWorkerId(job.getId(), workerId)) {
            throw new WorkerAlreadyAssignedException(workerId, job.getId());
        }
    }
}
