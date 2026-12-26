package com.trustage.job.service.assignment;

import com.trustage.job.entity.Job;

public interface AssignmentRule {
    void check(Job job, Long workerId);
}
