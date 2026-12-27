package com.trustage.company.client;

import com.trustage.company.exception.AuthServiceUnavailableException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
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
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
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
    void findByEmailForwardsTokenAndEncodesEmail() {
        server.expect(requestTo("http://auth-service/api/v1/auth/users?email=ivan%2Bwork%40example.com"))
                .andExpect(header("Authorization", "Bearer test-token"))
                .andRespond(withSuccess("""
                        {"id": 3, "firstName": "Иван", "lastName": "Петров"}
                        """, MediaType.APPLICATION_JSON));

        assertThat(userClient.findByEmail("ivan+work@example.com")).contains(new UserInfo(3L, "Иван", "Петров"));
        server.verify();
    }

    @Test
    void unknownEmailIsEmpty() {
        server.expect(requestTo("http://auth-service/api/v1/auth/users?email=missing%40example.com"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThat(userClient.findByEmail("missing@example.com")).isEmpty();
    }

    @Test
    void serverErrorMeansUnavailable() {
        server.expect(requestTo("http://auth-service/api/v1/auth/users?email=ivan%40example.com"))
                .andRespond(withServerError());

        assertThatThrownBy(() -> userClient.findByEmail("ivan@example.com"))
                .isInstanceOf(AuthServiceUnavailableException.class);
    }
}
