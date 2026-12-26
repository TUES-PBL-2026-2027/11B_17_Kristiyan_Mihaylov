package com.trustage.job.exception;

public class WorkerNotInCompanyException extends RuntimeException {
    public WorkerNotInCompanyException(Long workerId, Long companyId) {
        super("User " + workerId + " is not a worker in company " + companyId);
    }
}
