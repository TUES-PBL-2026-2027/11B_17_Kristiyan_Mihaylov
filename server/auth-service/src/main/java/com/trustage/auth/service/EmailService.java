package com.trustage.auth.service;

public interface EmailService {
    void sendVerificationEmail(String to, String firstName, String verificationLink);

    void sendPasswordResetEmail(String to, String firstName, String resetLink);
}
