package com.trustage.job.client;

import com.trustage.job.exception.AuthServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class RestUserClient implements UserClient {
    private final RestClient restClient;

    RestUserClient(RestClient.Builder builder, @Value("${app.services.auth}") String authServiceUrl) {
        this.restClient = builder
                .baseUrl(authServiceUrl)
                .requestInterceptor(new TokenForwardingInterceptor())
                .build();
    }

    @Override
    public UserInfo getCurrentUser() {
        try {
            return restClient.get()
                    .uri("/api/v1/auth/me")
                    .retrieve()
                    .requiredBody(UserInfo.class);
        } catch (RestClientException | IllegalStateException ex) {
            throw new AuthServiceUnavailableException(ex);
        }
    }
}
