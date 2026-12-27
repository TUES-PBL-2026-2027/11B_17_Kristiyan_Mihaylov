package com.trustage.feedback.exception;

public class JobServiceUnavailableException extends RuntimeException {
    public JobServiceUnavailableException(Throwable cause) {
        super("Job service is currently unavailable", cause);
    }
}
