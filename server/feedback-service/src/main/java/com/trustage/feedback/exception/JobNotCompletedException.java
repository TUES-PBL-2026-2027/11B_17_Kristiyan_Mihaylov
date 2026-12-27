package com.trustage.feedback.exception;

public class JobNotCompletedException extends RuntimeException {
    public JobNotCompletedException(Long jobId) {
        super("Job " + jobId + " is not completed yet");
    }
}
