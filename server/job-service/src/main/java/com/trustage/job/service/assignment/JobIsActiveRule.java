package com.trustage.job.service.assignment;

import com.trustage.job.entity.Job;
import com.trustage.job.exception.JobNotActiveException;

public class JobIsActiveRule extends AssignmentRule {

    @Override
    protected void check(Job job, Long workerId) {
        if (!job.getJobStatus().isActive()) {
            throw new JobNotActiveException(job.getId());
        }
    }
}
