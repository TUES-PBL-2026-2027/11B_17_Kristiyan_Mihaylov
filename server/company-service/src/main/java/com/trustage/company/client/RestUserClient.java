package com.trustage.company.client;

import com.trustage.company.exception.AuthServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Optional;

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
    public Optional<UserInfo> findByEmail(String email) {
        try {
            return Optional.ofNullable(restClient.get()
                    .uri("/api/v1/auth/users?email={email}", email)
                    .retrieve()
                    .body(UserInfo.class));
        } catch (HttpClientErrorException.NotFound ex) {
            return Optional.empty();
        } catch (RestClientException ex) {
            throw new AuthServiceUnavailableException(ex);
        }
    }
}
