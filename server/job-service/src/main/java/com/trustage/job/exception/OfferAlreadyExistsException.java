package com.trustage.job.exception;

public class OfferAlreadyExistsException extends RuntimeException {
    public OfferAlreadyExistsException(Long jobRequestId) {
        super("Job request " + jobRequestId + " already has an offer");
    }
}
