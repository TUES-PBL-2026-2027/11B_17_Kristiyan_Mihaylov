package com.trustage.job.service.assignment;

import com.trustage.job.entity.Job;

public abstract class AssignmentRule {
    private AssignmentRule next;

    public AssignmentRule then(AssignmentRule next) {
        this.next = next;
        return next;
    }

    public final void handle(Job job, Long workerId) {
        check(job, workerId);

        if (next != null) {
            next.handle(job, workerId);
        }
    }

    protected abstract void check(Job job, Long workerId);
}
