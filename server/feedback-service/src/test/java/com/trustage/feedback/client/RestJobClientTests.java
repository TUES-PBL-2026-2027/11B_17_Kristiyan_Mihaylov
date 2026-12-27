package com.trustage.feedback.client;

import com.trustage.feedback.exception.JobServiceUnavailableException;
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

class RestJobClientTests {
    private static final String JOB_URL = "http://job-service/api/v1/jobs/10";

    private MockRestServiceServer server;
    private JobClient jobClient;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        jobClient = new RestJobClient(builder, "http://job-service");

        Jwt jwt = Jwt.withTokenValue("test-token").header("alg", "RS256").subject("1").build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void findJobForwardsTokenAndReadsJob() {
        server.expect(requestTo(JOB_URL))
                .andExpect(header("Authorization", "Bearer test-token"))
                .andRespond(withSuccess("""
                        {"id": 10, "clientId": 1, "companyId": 7, "title": "Теч", "status": "COMPLETED"}
                        """, MediaType.APPLICATION_JSON));

        assertThat(jobClient.findJob(10L)).contains(new JobInfo(10L, 1L, 7L, JobStatus.COMPLETED));
        server.verify();
    }

    @Test
    void missingJobIsEmpty() {
        server.expect(requestTo(JOB_URL)).andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThat(jobClient.findJob(10L)).isEmpty();
    }

    @Test
    void serverErrorMeansUnavailable() {
        server.expect(requestTo(JOB_URL)).andRespond(withServerError());

        assertThatThrownBy(() -> jobClient.findJob(10L)).isInstanceOf(JobServiceUnavailableException.class);
    }
}
