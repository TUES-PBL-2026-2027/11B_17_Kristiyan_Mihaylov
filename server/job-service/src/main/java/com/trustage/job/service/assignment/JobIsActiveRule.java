package com.trustage.job.service.assignment;

import com.trustage.job.entity.Job;
import com.trustage.job.exception.JobNotActiveException;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class JobIsActiveRule implements AssignmentRule {

    @Override
    public void check(Job job, Long workerId) {
        if (!job.getJobStatus().isActive()) {
            throw new JobNotActiveException(job.getId());
        }
    }
}
