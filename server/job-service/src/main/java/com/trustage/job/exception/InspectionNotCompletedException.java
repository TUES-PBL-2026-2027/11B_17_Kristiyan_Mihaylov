package com.trustage.job.exception;

public class InspectionNotCompletedException extends RuntimeException {
    public InspectionNotCompletedException(Long jobRequestId) {
        super("The inspection for job request " + jobRequestId + " has not taken place yet");
    }
}
