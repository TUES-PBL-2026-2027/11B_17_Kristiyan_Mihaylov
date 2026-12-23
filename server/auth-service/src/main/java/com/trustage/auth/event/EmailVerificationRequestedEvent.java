package com.trustage.auth.event;

public record EmailVerificationRequestedEvent(String email, String firstName, String rawToken) {
}
