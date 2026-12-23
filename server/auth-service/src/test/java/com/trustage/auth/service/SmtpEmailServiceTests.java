package com.trustage.auth.service;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@SpringJUnitConfig(classes = {SmtpEmailService.class, LoggingEmailService.class},
        initializers = ConfigDataApplicationContextInitializer.class)
@ActiveProfiles("prod")
@TestPropertySource(properties = "MAIL_FROM=no-reply@example.com")
class SmtpEmailServiceTests {

    @MockitoBean
    private JavaMailSender mailSender;

    @Autowired
    private EmailService emailService;

    @Test
    void prodProfileSendsLinkOverSmtp() {
        emailService.sendVerificationEmail("ivan@example.com", "Иван", "http://localhost/link");

        ArgumentCaptor<SimpleMailMessage> message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(message.capture());
        assertThat(message.getValue().getFrom()).isEqualTo("no-reply@example.com");
        assertThat(message.getValue().getTo()).containsExactly("ivan@example.com");
        assertThat(message.getValue().getText()).contains("Иван", "http://localhost/link");
    }
}
