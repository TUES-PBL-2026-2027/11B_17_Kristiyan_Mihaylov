package com.trustage.company.exception;

public class InvitationAlreadyExistsException extends RuntimeException {
    public InvitationAlreadyExistsException(Long userId) {
        super("User " + userId + " is already invited to the company");
    }
}
