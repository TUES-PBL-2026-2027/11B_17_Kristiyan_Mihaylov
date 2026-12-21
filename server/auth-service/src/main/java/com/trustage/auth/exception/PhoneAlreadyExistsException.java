package com.trustage.auth.exception;

public class PhoneAlreadyExistsException extends RuntimeException {
    public PhoneAlreadyExistsException(String phoneNumber) {
        super("Phone number " + phoneNumber + " is already registered");
    }
}
