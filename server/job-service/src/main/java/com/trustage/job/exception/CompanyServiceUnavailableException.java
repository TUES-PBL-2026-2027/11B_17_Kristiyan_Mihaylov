package com.trustage.job.exception;

public class CompanyServiceUnavailableException extends RuntimeException {
    public CompanyServiceUnavailableException(Throwable cause) {
        super("Company service is currently unavailable", cause);
    }
}
