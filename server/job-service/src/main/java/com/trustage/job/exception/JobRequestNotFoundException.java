package com.trustage.job.exception;

public class JobRequestNotFoundException extends RuntimeException {
    public JobRequestNotFoundException(Long jobRequestId) {
        super("Job request " + jobRequestId + " was not found");
    }
}
