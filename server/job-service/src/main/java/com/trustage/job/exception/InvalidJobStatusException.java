package com.trustage.job.exception;

import com.trustage.job.entity.enums.JobStatus;

public class InvalidJobStatusException extends RuntimeException {
    public InvalidJobStatusException(JobStatus current, JobStatus next) {
        super("Job status cannot change from " + current + " to " + next);
    }
}
