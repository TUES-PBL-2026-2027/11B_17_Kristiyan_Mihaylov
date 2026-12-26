package com.trustage.job.exception;

public class JobNotFoundException extends RuntimeException {
    public JobNotFoundException(Long jobId) {
        super("Job " + jobId + " was not found");
    }
}
