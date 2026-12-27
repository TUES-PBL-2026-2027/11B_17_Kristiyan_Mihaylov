package com.trustage.feedback.client;

import com.trustage.feedback.exception.JobServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.util.Optional;

@Component
public class RestJobClient implements JobClient {
    private final RestClient restClient;

    RestJobClient(RestClient.Builder builder, @Value("${app.services.job}") String jobServiceUrl) {
        this.restClient = builder
                .baseUrl(jobServiceUrl)
                .requestInterceptor(RestJobClient::forwardToken)
                .build();
    }

    @Override
    public Optional<JobInfo> findJob(Long jobId) {
        try {
            return Optional.ofNullable(restClient.get()
                    .uri("/api/v1/jobs/{jobId}", jobId)
                    .retrieve()
                    .body(JobInfo.class));
        }

        catch (HttpClientErrorException.NotFound ex) {
            return Optional.empty();
        }

        catch (RestClientException ex) {
            throw new JobServiceUnavailableException(ex);
        }

    }

    private static ClientHttpResponse forwardToken(HttpRequest request, byte[] body, ClientHttpRequestExecution execution) throws IOException {

        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken authentication) {
            request.getHeaders().setBearerAuth(authentication.getToken().getTokenValue());
        }

        return execution.execute(request, body);
    }
}
