package com.trustage.job.exception;

public class JobNotActiveException extends RuntimeException {
    public JobNotActiveException(Long jobId) {
        super("Job " + jobId + " is already completed or cancelled");
    }
}
