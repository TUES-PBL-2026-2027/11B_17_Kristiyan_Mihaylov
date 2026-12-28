package com.trustage.auth.exception;

public class AdminAlreadyExistsException extends RuntimeException {
    public AdminAlreadyExistsException(Long userId) {
        super("User " + userId + " is already an admin");
    }
}
