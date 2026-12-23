package com.trustage.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;

@ConfigurationProperties("app.jwt")
public record JwtProperties(String issuer,
                            RSAPrivateKey privateKey,
                            RSAPublicKey publicKey,
                            Duration accessTokenTtl,
                            Duration refreshTokenTtl) {
}
