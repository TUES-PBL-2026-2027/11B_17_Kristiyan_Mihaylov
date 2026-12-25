package com.trustage.company.exception;

public class MemberNotFoundException extends RuntimeException {
    public MemberNotFoundException(Long userId) {
        super("User " + userId + " is not a member of the company");
    }
}
