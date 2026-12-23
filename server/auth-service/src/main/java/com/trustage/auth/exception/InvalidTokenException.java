package com.trustage.auth.exception;

public class InvalidTokenException extends RuntimeException {
    public InvalidTokenException() {
        super("The token is invalid or has expired");
    }
}
