package com.trustage.job.client;

import com.trustage.job.entity.enums.ServiceType;
import com.trustage.job.exception.CompanyServiceUnavailableException;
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
import java.util.List;
import java.util.Optional;

@Component
public class RestCompanyClient implements CompanyClient {
    private final RestClient restClient;

    RestCompanyClient(RestClient.Builder builder, @Value("${app.services.company}") String companyServiceUrl) {
        this.restClient = builder
                .baseUrl(companyServiceUrl)
                .requestInterceptor(RestCompanyClient::forwardToken)
                .build();
    }

    @Override
    public Optional<CompanyInfo> findCompany(Long companyId) {
        return get(CompanyInfo.class, "/api/v1/companies/{companyId}", companyId);
    }

    @Override
    public Optional<CompanyRole> findRole(Long companyId, Long userId) {
        return get(MemberResponse.class, "/api/v1/companies/{companyId}/members/{userId}", companyId, userId)
                .map(MemberResponse::role);
    }

    @Override
    public Optional<CompanyWorkers> findWorkers(Long companyId) {
        return get(CompanyWorkers.class, "/api/v1/companies/{companyId}/workers", companyId);
    }

    @Override
    public List<CompanyWorkers> searchWorkers(ServiceType serviceType, String city) {
        return get(CompanyWorkers[].class, "/api/v1/companies/workers?serviceType={serviceType}&city={city}",
                serviceType, city == null ? "" : city)
                .map(List::of)
                .orElse(List.of());
    }

    private <T> Optional<T> get(Class<T> responseType, String path, Object... variables) {
        try {
            return Optional.ofNullable(restClient.get()
                    .uri(path, variables)
                    .retrieve()
                    .body(responseType));
        } catch (HttpClientErrorException.NotFound | HttpClientErrorException.Forbidden ex) {
            return Optional.empty();
        } catch (RestClientException ex) {
            throw new CompanyServiceUnavailableException(ex);
        }
    }

    private static ClientHttpResponse forwardToken(HttpRequest request,
                                                   byte[] body,
                                                   ClientHttpRequestExecution execution) throws IOException {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken authentication) {
            request.getHeaders().setBearerAuth(authentication.getToken().getTokenValue());
        }
        return execution.execute(request, body);
    }

    private record MemberResponse(CompanyRole role) {
    }
}
