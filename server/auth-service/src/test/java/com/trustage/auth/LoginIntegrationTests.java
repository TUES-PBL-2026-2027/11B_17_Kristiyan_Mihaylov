package com.trustage.auth;

import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jwt.SignedJWT;
import com.trustage.auth.entity.User;
import com.trustage.auth.repository.RefreshTokenRepository;
import com.trustage.auth.repository.UserRepository;
import com.trustage.auth.service.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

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
class LoginIntegrationTests {
    private static final String EMAIL = "ivan@example.com";
    private static final String PASSWORD = "password123";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private RefreshTokenRepository refreshTokenRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @MockitoBean
    private EmailService emailService;

    private User user;

    @BeforeEach
    void createVerifiedUser() {
        userRepository.deleteAll();
        user = new User();
        user.setFirstName("Ivan");
        user.setLastName("Petrov");
        user.setPhoneNumber("+359888123456");
        user.setEmail(EMAIL);
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        user.setEmailVerified(true);
        user = userRepository.save(user);
    }

    @Test
    void loginReturnsTokenThatOpensMe() throws Exception {
        String body = body(login("Ivan@Example.com", PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900)));

        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + read(body, "accessToken")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        assertThat(userRepository.findByEmail(EMAIL).orElseThrow().getLastLoginAt()).isNotNull();
    }

    @Test
    void anotherServiceCanVerifyTokenWithPublishedKey() throws Exception {
        SignedJWT jwt = SignedJWT.parse(read(body(login(EMAIL, PASSWORD)), "accessToken"));

        String jwks = body(mockMvc.perform(get("/.well-known/jwks.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keys[0].d").doesNotExist()));
        var key = JWKSet.parse(jwks).getKeyByKeyId(jwt.getHeader().getKeyID());

        assertThat(jwt.verify(new RSASSAVerifier(key.toRSAKey()))).isTrue();
        assertThat(jwt.getJWTClaimsSet().getSubject()).isEqualTo(user.getId().toString());
        assertThat(jwt.getJWTClaimsSet().getIssuer()).isEqualTo("trustage-auth");
        assertThat(jwt.getJWTClaimsSet().getStringClaim("role")).isEqualTo("USER");
    }

    @Test
    void loggedInUserFindsOnlyActiveUsersByEmail() throws Exception {
        String header = "Bearer " + read(body(login(EMAIL, PASSWORD)), "accessToken");

        mockMvc.perform(get("/api/v1/auth/users").param("email", EMAIL)).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/auth/users").param("email", "Ivan@Example.com").header("Authorization", header))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.getId()))
                .andExpect(jsonPath("$.firstName").value("Ivan"))
                .andExpect(jsonPath("$.phoneNumber").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        mockMvc.perform(get("/api/v1/auth/users").param("email", "missing@example.com").header("Authorization", header))
                .andExpect(status().isNotFound());

        user = userRepository.findByEmail(EMAIL).orElseThrow();
        user.setEmailVerified(false);
        userRepository.save(user);
        mockMvc.perform(get("/api/v1/auth/users").param("email", EMAIL).header("Authorization", header))
                .andExpect(status().isNotFound());
    }

    @Test
    void meRejectsMissingAndTamperedToken() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());

        String[] parts = read(body(login(EMAIL, PASSWORD)), "accessToken").split("\\.");
        String tampered = parts[0] + "." + parts[1] + "." + new StringBuilder(parts[2]).reverse();
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + tampered))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongEmailAndWrongPasswordLookTheSame() throws Exception {
        String wrongPassword = body(login(EMAIL, "wrong-password").andExpect(status().isUnauthorized()));
        String wrongEmail = body(login("missing@example.com", PASSWORD).andExpect(status().isUnauthorized()));

        assertThat(wrongPassword).isEqualTo(wrongEmail);
    }

    @Test
    void unverifiedAndDisabledUsersCannotLogIn() throws Exception {
        user.setEmailVerified(false);
        user = userRepository.save(user);
        login(EMAIL, PASSWORD).andExpect(status().isForbidden());

        user.setEmailVerified(true);
        user.setEnabled(false);
        user = userRepository.save(user);
        login(EMAIL, PASSWORD).andExpect(status().isForbidden());
    }

    @Test
    void refreshRotatesTokenAndReuseEndsAllSessions() throws Exception {
        String first = read(body(login(EMAIL, PASSWORD)), "refreshToken");
        String second = read(body(refresh(first).andExpect(status().isOk())), "refreshToken");
        assertThat(second).isNotEqualTo(first);

        refresh(first).andExpect(status().isUnauthorized());

        assertThat(refreshTokenRepository.count()).isZero();
        refresh(second).andExpect(status().isUnauthorized());
    }

    @Test
    void parallelRefreshesCannotBothSucceed() throws Exception {
        String token = read(body(login(EMAIL, PASSWORD)), "refreshToken");
        Callable<Integer> call = () -> refresh(token).andReturn().getResponse().getStatus();

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> result : executor.invokeAll(List.of(call, call))) {
                statuses.add(result.get());
            }
            assertThat(statuses).containsExactlyInAnyOrder(200, 401);
        }
    }

    @Test
    void logoutEndsOnlyThatSession() throws Exception {
        String phone = read(body(login(EMAIL, PASSWORD)), "refreshToken");
        String tablet = read(body(login(EMAIL, PASSWORD)), "refreshToken");

        postJson("/logout", "{\"refreshToken\":\"%s\"}".formatted(phone)).andExpect(status().isNoContent());

        refresh(phone).andExpect(status().isUnauthorized());
        refresh(tablet).andExpect(status().isOk());
    }

    @Test
    void passwordResetChangesPasswordOnceAndEndsSessions() throws Exception {
        String session = read(body(login(EMAIL, PASSWORD)), "refreshToken");
        forgotPassword(EMAIL).andExpect(status().isAccepted());
        String token = awaitResetToken();

        resetPassword(token, "парола-на-кирилица").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.newPassword").exists());
        resetPassword(token, "new-password123").andExpect(status().isOk());

        login(EMAIL, PASSWORD).andExpect(status().isUnauthorized());
        login(EMAIL, "new-password123").andExpect(status().isOk());
        refresh(session).andExpect(status().isUnauthorized());
        resetPassword(token, "other-password123").andExpect(status().isBadRequest());
    }

    @Test
    void forgotPasswordDoesNotRevealMissingAccount() throws Exception {
        forgotPassword("missing@example.com").andExpect(status().isAccepted());

        verify(emailService, after(300).never()).sendPasswordResetEmail(any(), any(), any());
    }

    private ResultActions login(String email, String password) throws Exception {
        return postJson("/login", "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password));
    }

    private ResultActions refresh(String token) throws Exception {
        return postJson("/refresh", "{\"refreshToken\":\"%s\"}".formatted(token));
    }

    private ResultActions forgotPassword(String email) throws Exception {
        return postJson("/forgot-password", "{\"email\":\"%s\"}".formatted(email));
    }

    private ResultActions resetPassword(String token, String newPassword) throws Exception {
        return postJson("/reset-password", "{\"token\":\"%s\",\"newPassword\":\"%s\"}".formatted(token, newPassword));
    }

    private ResultActions postJson(String path, String json) throws Exception {
        return mockMvc.perform(post("/api/v1/auth" + path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private String awaitResetToken() {
        ArgumentCaptor<String> link = ArgumentCaptor.forClass(String.class);
        verify(emailService, timeout(5000)).sendPasswordResetEmail(eq(EMAIL), eq("Ivan"), link.capture());
        assertThat(link.getValue()).startsWith("trustage://reset-password?token=");
        return link.getValue().substring(link.getValue().indexOf('=') + 1);
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }

    private static String read(String json, String field) {
        return JsonPath.read(json, "$." + field);
    }
}
