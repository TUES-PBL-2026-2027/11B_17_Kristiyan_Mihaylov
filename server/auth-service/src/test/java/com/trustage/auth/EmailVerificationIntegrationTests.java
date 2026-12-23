package com.trustage.auth;

import com.trustage.auth.entity.EmailVerificationToken;
import com.trustage.auth.repository.EmailVerificationTokenRepository;
import com.trustage.auth.repository.UserRepository;
import com.trustage.auth.service.EmailService;
import com.trustage.auth.service.TokenGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class EmailVerificationIntegrationTests {
    private static final String EMAIL = "ivan@example.com";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private EmailVerificationTokenRepository tokenRepository;
    @Autowired
    private TokenGenerator tokenGenerator;
    @MockitoBean
    private EmailService emailService;

    @BeforeEach
    void cleanDatabase() {
        userRepository.deleteAll();
    }

    @Test
    void registrationEmailsLinkAndStoresOnlyHash() throws Exception {
        register().andExpect(status().isCreated()).andExpect(jsonPath("$.emailVerified").value(false));

        String rawToken = awaitToken(1);

        assertThat(tokenRepository.findAll()).singleElement()
                .extracting(EmailVerificationToken::getTokenHash)
                .isEqualTo(tokenGenerator.hash(rawToken));
    }

    @Test
    void tokenVerifiesEmailOnlyOnce() throws Exception {
        register();
        String rawToken = awaitToken(1);

        verifyEmail(rawToken).andExpect(status().isOk());
        assertThat(userRepository.findByEmail(EMAIL).orElseThrow().isEmailVerified()).isTrue();
        verifyEmail(rawToken).andExpect(status().isBadRequest());
    }

    @Test
    void rejectsExpiredUnknownAndMissingToken() throws Exception {
        register();
        String rawToken = awaitToken(1);
        EmailVerificationToken token = tokenRepository.findByTokenHash(tokenGenerator.hash(rawToken)).orElseThrow();
        token.setExpiresAt(Instant.now().minusSeconds(1));
        tokenRepository.save(token);

        verifyEmail(rawToken).andExpect(status().isBadRequest());
        verifyEmail("unknown").andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/auth/verify-email")).andExpect(status().isBadRequest());
        assertThat(userRepository.findByEmail(EMAIL).orElseThrow().isEmailVerified()).isFalse();
    }

    @Test
    void resendReplacesOldToken() throws Exception {
        register();
        String oldToken = awaitToken(1);

        resend("Ivan@Example.com").andExpect(status().isAccepted());
        String newToken = awaitToken(2);

        verifyEmail(oldToken).andExpect(status().isBadRequest());
        verifyEmail(newToken).andExpect(status().isOk());
    }

    @Test
    void resendDoesNotRevealWhetherAccountNeedsVerification() throws Exception {
        register();
        verifyEmail(awaitToken(1)).andExpect(status().isOk());

        resend(EMAIL).andExpect(status().isAccepted());
        resend("missing@example.com").andExpect(status().isAccepted());

        verify(emailService, after(300).times(1)).sendVerificationEmail(any(), any(), any());
    }

    @Test
    void failedRegistrationSendsNoEmail() throws Exception {
        register();
        awaitToken(1);

        register().andExpect(status().isConflict());

        verify(emailService, after(300).times(1)).sendVerificationEmail(any(), any(), any());
    }

    private ResultActions register() throws Exception {
        return mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"firstName":"Ivan","lastName":"Petrov","phoneNumber":"0888123456",
                 "email":"%s","password":"password123"}
                """.formatted(EMAIL)));
    }

    private ResultActions verifyEmail(String token) throws Exception {
        return mockMvc.perform(get("/api/v1/auth/verify-email").param("token", token));
    }

    private ResultActions resend(String email) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/resend-verification")
                .contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"%s\"}".formatted(email)));
    }

    private String awaitToken(int expectedEmails) {
        ArgumentCaptor<String> link = ArgumentCaptor.forClass(String.class);
        verify(emailService, timeout(5000).times(expectedEmails))
                .sendVerificationEmail(eq(EMAIL), eq("Ivan"), link.capture());
        return link.getValue().substring(link.getValue().indexOf("token=") + "token=".length());
    }
}
