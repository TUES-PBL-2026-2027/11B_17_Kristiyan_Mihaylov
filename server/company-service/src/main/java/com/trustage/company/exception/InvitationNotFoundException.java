package com.trustage.company.exception;

public class InvitationNotFoundException extends RuntimeException {
    public InvitationNotFoundException(Long invitationId) {
        super("Invitation " + invitationId + " was not found");
    }
}
