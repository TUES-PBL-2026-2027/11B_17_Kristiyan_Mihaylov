package com.trustage.auth.service;

public interface EmailService {
    void sendVerificationEmail(String to, String firstName, String verificationLink);
}
