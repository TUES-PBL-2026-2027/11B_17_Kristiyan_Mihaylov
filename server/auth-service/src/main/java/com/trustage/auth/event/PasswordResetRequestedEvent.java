package com.trustage.auth.event;

public record PasswordResetRequestedEvent(String email, String firstName, String rawToken) {
}
