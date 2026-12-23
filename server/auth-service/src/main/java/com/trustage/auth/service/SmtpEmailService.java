package com.trustage.auth.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@Profile("prod")
public class SmtpEmailService implements EmailService {
    private final JavaMailSender mailSender;
    private final String from;

    SmtpEmailService(JavaMailSender mailSender, @Value("${app.mail-from}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    @Override
    public void sendVerificationEmail(String to, String firstName, String verificationLink) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject("Потвърди имейла си в Trustage");
        message.setText("""
                Здравей, %s!

                Отвори линка, за да потвърдиш имейла си:
                %s

                Ако не си се регистрирал(а) в Trustage, игнорирай това съобщение.
                """.formatted(firstName, verificationLink));
        mailSender.send(message);
    }
}
