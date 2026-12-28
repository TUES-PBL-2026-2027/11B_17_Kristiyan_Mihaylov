package com.trustage.auth.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Service
@Profile("prod")
public class SmtpEmailService implements EmailService {
    private static final ClassPathResource LOGO = new ClassPathResource("email/logo.png");
    private static final ClassPathResource SCENE = new ClassPathResource("email/scene.png");

    private final JavaMailSender mailSender;
    private final String from;
    private final String template;

    SmtpEmailService(JavaMailSender mailSender, @Value("${app.mail-from}") String from) throws IOException {
        this.mailSender = mailSender;
        this.from = from;
        this.template = new ClassPathResource("email/action.html").getContentAsString(StandardCharsets.UTF_8);
    }

    @Override
    public void sendVerificationEmail(String to, String firstName, String verificationLink) {
        send(to, firstName, verificationLink, new Content(
                "Потвърди имейла си в Trustage",
                "Потвърди имейла си",
                "Остава една стъпка. Потвърди, че този имейл е твой, и профилът ти в Trustage е готов.",
                "Потвърди имейла",
                "Линкът важи 24 часа.",
                "Ако не си се регистрирал(а) в Trustage, игнорирай това съобщение."));
    }

    @Override
    public void sendPasswordResetEmail(String to, String firstName, String resetLink) {
        send(to, firstName, resetLink, new Content(
                "Смяна на парола в Trustage",
                "Избери нова парола",
                "Получихме заявка за смяна на паролата ти в Trustage.",
                "Смени паролата",
                "Линкът важи 30 минути.",
                "Ако не си поискал(а) смяна на паролата, игнорирай това съобщение."));
    }

    private void send(String to, String firstName, String link, Content content) {
        mailSender.send(mimeMessage -> {
            MimeMessageHelper message = new MimeMessageHelper(mimeMessage, true, StandardCharsets.UTF_8.name());
            message.setFrom(from);
            message.setTo(to);
            message.setSubject(content.subject());
            message.setText(toText(firstName, link, content), toHtml(firstName, link, content));
            message.addInline("logo", LOGO, "image/png");
            message.addInline("scene", SCENE, "image/png");
        });
    }

    private String toText(String firstName, String link, Content content) {
        return """
                Здравей, %s!

                %s

                %s:
                %s

                %s
                %s
                """.formatted(firstName, content.message(), content.button(), link, content.validity(), content.ignore());
    }

    private String toHtml(String firstName, String link, Content content) {
        return template
                .replace("{{title}}", content.title())
                .replace("{{message}}", content.message())
                .replace("{{button}}", content.button())
                .replace("{{validity}}", content.validity())
                .replace("{{ignore}}", content.ignore())
                .replace("{{link}}", escape(link))
                .replace("{{name}}", escape(firstName));
    }

    private String escape(String value) {
        return HtmlUtils.htmlEscape(value, StandardCharsets.UTF_8.name());
    }

    private record Content(String subject, String title, String message, String button, String validity,
                           String ignore) {
    }
}
