package com.trustage.auth.event;

import com.trustage.auth.config.AppProperties;
import com.trustage.auth.service.EmailService;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PasswordResetListener {
    private final EmailService emailService;
    private final AppProperties appProperties;

    PasswordResetListener(EmailService emailService, AppProperties appProperties) {
        this.emailService = emailService;
        this.appProperties = appProperties;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPasswordResetRequested(PasswordResetRequestedEvent event) {
        String link = appProperties.passwordReset().url() + "?token=" + event.rawToken();
        emailService.sendPasswordResetEmail(event.email(), event.firstName(), link);
    }
}
