package com.trustage.auth.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@Profile("dev")
public class LoggingEmailService implements EmailService {

    @Override
    public void sendVerificationEmail(String to, String firstName, String verificationLink) {
        log.info("Verification email for {}: {}", to, verificationLink);
    }

    @Override
    public void sendPasswordResetEmail(String to, String firstName, String resetLink) {
        log.info("Password reset email for {}: {}", to, resetLink);
    }
}
