package com.trustage.company.exception;

public class MemberAlreadyExistsException extends RuntimeException {
    public MemberAlreadyExistsException(Long userId) {
        super("User " + userId + " is already a member of the company");
    }
}
