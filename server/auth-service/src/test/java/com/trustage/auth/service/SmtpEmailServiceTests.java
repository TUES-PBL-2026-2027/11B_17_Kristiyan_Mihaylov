package com.trustage.auth.service;

import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessagePreparator;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@SpringJUnitConfig(classes = {SmtpEmailService.class, LoggingEmailService.class},
        initializers = ConfigDataApplicationContextInitializer.class)
@TestPropertySource(properties = {"spring.profiles.active=prod", "MAIL_FROM=no-reply@example.com"})
class SmtpEmailServiceTests {

    @MockitoBean
    private JavaMailSender mailSender;

    @Autowired
    private EmailService emailService;

    @Test
    void prodProfileSendsLinkOverSmtp() throws Exception {
        emailService.sendVerificationEmail("ivan@example.com", "Иван", "http://localhost/link");

        MimeMessage message = sentMessage();
        assertThat(message.getFrom()).extracting(Object::toString).containsExactly("no-reply@example.com");
        assertThat(message.getAllRecipients()).extracting(Object::toString).containsExactly("ivan@example.com");
        assertThat(message.getSubject()).isEqualTo("Потвърди имейла си в Trustage");
        MimeMessageParser parts = new MimeMessageParser(message);
        assertThat(parts.text("text/plain")).contains("Иван", "http://localhost/link");
        assertThat(parts.text("text/html")).contains("Иван", "href=\"http://localhost/link\"").doesNotContain("{{");
        assertThat(parts.contentIds()).containsExactlyInAnyOrder("<logo>", "<scene>");
    }

    @Test
    void namesAreEscapedInHtml() throws Exception {
        emailService.sendPasswordResetEmail("ivan@example.com", "<b>Иван</b>", "http://localhost/link");

        assertThat(new MimeMessageParser(sentMessage()).text("text/html"))
                .contains("&lt;b&gt;Иван&lt;/b&gt;").doesNotContain("<b>");
    }

    private MimeMessage sentMessage() throws Exception {
        ArgumentCaptor<MimeMessagePreparator> preparator = ArgumentCaptor.forClass(MimeMessagePreparator.class);
        verify(mailSender).send(preparator.capture());
        MimeMessage message = new MimeMessage((Session) null);
        preparator.getValue().prepare(message);
        message.saveChanges();
        return message;
    }

    private record MimeMessageParser(Part root) {

        private String text(String type) throws Exception {
            return leaves(root).stream().filter(part -> isType(part, type))
                    .map(MimeMessageParser::content).findFirst().orElseThrow();
        }

        private List<String> contentIds() throws Exception {
            List<String> ids = new ArrayList<>();
            for (Part part : leaves(root)) {
                if (part.getHeader("Content-ID") != null) {
                    ids.add(part.getHeader("Content-ID")[0]);
                }
            }
            return ids;
        }

        private static List<Part> leaves(Part part) throws Exception {
            if (!(part.getContent() instanceof Multipart multipart)) {
                return List.of(part);
            }
            List<Part> leaves = new ArrayList<>();
            for (int i = 0; i < multipart.getCount(); i++) {
                leaves.addAll(leaves(multipart.getBodyPart(i)));
            }
            return leaves;
        }

        private static boolean isType(Part part, String type) {
            try {
                return part.isMimeType(type);
            } catch (MessagingException ex) {
                throw new IllegalStateException(ex);
            }
        }

        private static String content(Part part) {
            try {
                return part.getContent().toString();
            } catch (IOException | MessagingException ex) {
                throw new IllegalStateException(ex);
            }
        }
    }
}
