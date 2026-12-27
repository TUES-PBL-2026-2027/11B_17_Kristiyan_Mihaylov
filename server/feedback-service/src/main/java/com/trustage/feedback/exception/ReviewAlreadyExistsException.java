package com.trustage.feedback.exception;

public class ReviewAlreadyExistsException extends RuntimeException {
    public ReviewAlreadyExistsException(Long jobId) {
        super("Job " + jobId + " is already reviewed");
    }
}
