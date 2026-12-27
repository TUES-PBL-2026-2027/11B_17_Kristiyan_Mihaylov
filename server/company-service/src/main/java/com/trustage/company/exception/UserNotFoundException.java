package com.trustage.company.exception;

public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(String email) {
        super("No verified user with email " + email + " was found");
    }
}
