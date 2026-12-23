package com.trustage.auth.event;

import com.trustage.auth.config.AppProperties;
import com.trustage.auth.service.EmailService;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class EmailVerificationListener {
    private static final String VERIFY_PATH = "/api/v1/auth/verify-email?token=";

    private final EmailService emailService;
    private final AppProperties appProperties;

    EmailVerificationListener(EmailService emailService, AppProperties appProperties) {
        this.emailService = emailService;
        this.appProperties = appProperties;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onVerificationRequested(EmailVerificationRequestedEvent event) {
        String link = appProperties.baseUrl() + VERIFY_PATH + event.rawToken();
        emailService.sendVerificationEmail(event.email(), event.firstName(), link);
    }
}
