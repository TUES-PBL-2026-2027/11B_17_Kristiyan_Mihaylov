package com.trustage.feedback.exception;

public class JobNotFoundException extends RuntimeException {
    public JobNotFoundException(Long jobId) {
        super("Job " + jobId + " was not found");
    }
}
