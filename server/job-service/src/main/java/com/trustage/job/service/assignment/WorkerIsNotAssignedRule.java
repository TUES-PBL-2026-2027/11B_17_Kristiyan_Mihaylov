package com.trustage.job.service.assignment;

import com.trustage.job.entity.Job;
import com.trustage.job.exception.WorkerAlreadyAssignedException;
import com.trustage.job.repository.JobAssignmentRepository;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
public class WorkerIsNotAssignedRule implements AssignmentRule {
    private final JobAssignmentRepository jobAssignmentRepository;

    WorkerIsNotAssignedRule(JobAssignmentRepository jobAssignmentRepository) {
        this.jobAssignmentRepository = jobAssignmentRepository;
    }

    @Override
    public void check(Job job, Long workerId) {
        if (jobAssignmentRepository.existsByJobIdAndWorkerId(job.getId(), workerId)) {
            throw new WorkerAlreadyAssignedException(workerId, job.getId());
        }
    }
}
