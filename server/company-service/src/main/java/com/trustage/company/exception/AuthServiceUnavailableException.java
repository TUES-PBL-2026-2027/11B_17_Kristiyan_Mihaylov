package com.trustage.company.exception;

public class AuthServiceUnavailableException extends RuntimeException {
    public AuthServiceUnavailableException(Throwable cause) {
        super("Auth service is currently unavailable", cause);
    }
}
