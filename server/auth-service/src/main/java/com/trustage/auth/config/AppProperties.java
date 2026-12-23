package com.trustage.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("app")
public record AppProperties(String baseUrl, EmailVerification emailVerification, PasswordReset passwordReset) {

    public record EmailVerification(Duration tokenTtl) {
    }

    public record PasswordReset(Duration tokenTtl, String url) {
    }
}
