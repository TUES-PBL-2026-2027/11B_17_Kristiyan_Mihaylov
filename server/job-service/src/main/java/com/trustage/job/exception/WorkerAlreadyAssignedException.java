package com.trustage.job.exception;

public class WorkerAlreadyAssignedException extends RuntimeException {
    public WorkerAlreadyAssignedException(Long workerId, Long jobId) {
        super("Worker " + workerId + " is already assigned to job " + jobId);
    }
}
