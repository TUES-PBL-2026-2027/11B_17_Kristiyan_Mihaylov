package com.trustage.job.exception;

public class WorkerNotAvailableException extends RuntimeException {
    public WorkerNotAvailableException(Long workerId) {
        super("Worker " + workerId + " is not available at this time");
    }
}
