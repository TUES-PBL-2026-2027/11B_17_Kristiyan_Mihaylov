package com.trustage.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("app")
public record AppProperties(String baseUrl, EmailVerification emailVerification) {

    public record EmailVerification(Duration tokenTtl) {
    }
}
