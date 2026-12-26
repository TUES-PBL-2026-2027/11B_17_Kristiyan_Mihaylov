package com.trustage.job.exception;

public class JobRequestNotOpenException extends RuntimeException {
    public JobRequestNotOpenException(Long jobRequestId) {
        super("Job request " + jobRequestId + " is not open");
    }
}
