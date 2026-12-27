package com.trustage.job.exception;

public class AuthServiceUnavailableException extends RuntimeException {
    public AuthServiceUnavailableException(Throwable cause) {
        super("Auth service is currently unavailable", cause);
    }
}
