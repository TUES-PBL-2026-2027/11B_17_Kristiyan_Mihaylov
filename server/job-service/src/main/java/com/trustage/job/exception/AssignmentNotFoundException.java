package com.trustage.job.exception;

public class AssignmentNotFoundException extends RuntimeException {
    public AssignmentNotFoundException(Long workerId, Long jobId) {
        super("Worker " + workerId + " is not assigned to job " + jobId);
    }
}
