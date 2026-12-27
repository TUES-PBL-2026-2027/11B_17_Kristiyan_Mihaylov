package com.trustage.job.client;

import com.trustage.job.exception.AuthServiceUnavailableException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class RestUserClientTests {
    private MockRestServiceServer server;
    private UserClient userClient;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        userClient = new RestUserClient(builder, "http://auth-service");

        Jwt jwt = Jwt.withTokenValue("test-token").header("alg", "RS256").subject("1").build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getCurrentUserForwardsTokenAndReadsContact() {
        server.expect(requestTo("http://auth-service/api/v1/auth/me"))
                .andExpect(header("Authorization", "Bearer test-token"))
                .andRespond(withSuccess("""
                        {"id": 1, "firstName": "Мария", "lastName": "Иванова", "phoneNumber": "+359888123456",
                         "email": "maria@example.com", "role": "USER"}
                        """, MediaType.APPLICATION_JSON));

        assertThat(userClient.getCurrentUser()).isEqualTo(new UserInfo("Мария", "Иванова", "+359888123456"));
        server.verify();
    }

    @Test
    void serverErrorMeansUnavailable() {
        server.expect(requestTo("http://auth-service/api/v1/auth/me")).andRespond(withServerError());

        assertThatThrownBy(() -> userClient.getCurrentUser()).isInstanceOf(AuthServiceUnavailableException.class);
    }
}
