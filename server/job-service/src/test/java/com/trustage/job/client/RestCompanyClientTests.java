package com.trustage.job.client;

import com.trustage.job.entity.enums.ServiceType;
import com.trustage.job.exception.CompanyServiceUnavailableException;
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

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class RestCompanyClientTests {

    private static final String COMPANY_URL = "http://company-service/api/v1/companies/7";
    private static final String MEMBER_URL = COMPANY_URL + "/members/3";

    private MockRestServiceServer server;
    private CompanyClient companyClient;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        companyClient = new RestCompanyClient(builder, "http://company-service");

        Jwt jwt = Jwt.withTokenValue("test-token").header("alg", "RS256").subject("3").build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void findRoleForwardsTokenAndReadsRole() {
        server.expect(requestTo(MEMBER_URL))
                .andExpect(header("Authorization", "Bearer test-token"))
                .andRespond(withSuccess("""
                        {"id": 1, "companyId": 7, "userId": 3, "role": "MANAGER",
                         "createdAt": "2026-12-26T10:00:00Z"}
                        """, MediaType.APPLICATION_JSON));

        assertThat(companyClient.findRole(7L, 3L)).contains(CompanyRole.MANAGER);
        server.verify();
    }

    @Test
    void findCompanyReadsStatus() {
        server.expect(requestTo(COMPANY_URL))
                .andRespond(withSuccess("""
                        {"id": 7, "name": "Test", "status": "APPROVED"}
                        """, MediaType.APPLICATION_JSON));

        assertThat(companyClient.findCompany(7L))
                .contains(new CompanyInfo(7L, CompanyStatus.APPROVED));
    }

    @Test
    void searchWorkersEncodesCityAndReadsList() {
        server.expect(requestTo("http://company-service/api/v1/companies/workers?serviceType=PLUMBING&city="
                        + URLEncoder.encode("София", StandardCharsets.UTF_8)))
                .andRespond(withSuccess("""
                        [{"companyId": 7, "companyName": "Test", "city": "София", "serviceType": "PLUMBING",
                          "workers": [{"userId": 3, "displayName": "Иван Петров"}]}]
                        """, MediaType.APPLICATION_JSON));

        assertThat(companyClient.searchWorkers(ServiceType.PLUMBING, "София"))
                .containsExactly(new CompanyWorkers(7L, "Test", "София", ServiceType.PLUMBING,
                        List.of(new Worker(3L, "Иван Петров"))));
    }

    @Test
    void companyThatIsNotVisibleHasNoWorkers() {
        server.expect(requestTo(COMPANY_URL + "/workers")).andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThat(companyClient.findWorkers(7L)).isEmpty();
    }

    @Test
    void missingMemberHasNoRole() {
        server.expect(requestTo(MEMBER_URL)).andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThat(companyClient.findRole(7L, 3L)).isEmpty();
    }

    @Test
    void callerOutsideCompanyHasNoRole() {
        server.expect(requestTo(MEMBER_URL)).andRespond(withStatus(HttpStatus.FORBIDDEN));

        assertThat(companyClient.findRole(7L, 3L)).isEmpty();
    }

    @Test
    void serverErrorMeansUnavailable() {
        server.expect(requestTo(MEMBER_URL)).andRespond(withServerError());

        assertThatThrownBy(() -> companyClient.findRole(7L, 3L))
                .isInstanceOf(CompanyServiceUnavailableException.class);
    }

    @Test
    void connectionFailureMeansUnavailable() {
        server.expect(requestTo(MEMBER_URL)).andRespond(withException(new IOException("refused")));

        assertThatThrownBy(() -> companyClient.findRole(7L, 3L))
                .isInstanceOf(CompanyServiceUnavailableException.class);
    }
}
