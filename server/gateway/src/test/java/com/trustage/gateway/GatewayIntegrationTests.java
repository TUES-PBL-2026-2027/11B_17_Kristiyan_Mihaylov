package com.trustage.gateway;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class GatewayIntegrationTests {
    private static final String ISSUER = "trustage-auth";
    private static final RSAKey SIGNING_KEY = newKey();
    private static final HttpServer AUTH_SERVICE = startAuthService();

    @Value("${local.server.port}")
    private int port;

    private WebTestClient client;

    @DynamicPropertySource
    static void authServiceUrl(DynamicPropertyRegistry registry) {
        registry.add("AUTH_SERVICE_URL", () -> "http://127.0.0.1:" + AUTH_SERVICE.getAddress().getPort());
        registry.add("COMPANY_SERVICE_URL", () -> "http://127.0.0.1:" + AUTH_SERVICE.getAddress().getPort());
        registry.add("JOB_SERVICE_URL", () -> "http://127.0.0.1:" + AUTH_SERVICE.getAddress().getPort());
        registry.add("FEEDBACK_SERVICE_URL", () -> "http://127.0.0.1:" + AUTH_SERVICE.getAddress().getPort());
    }

    @BeforeEach
    void createClient() {
        client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
    }

    @AfterAll
    static void stopAuthService() {
        AUTH_SERVICE.stop(0);
    }

    @Test
    void routesAuthRequestsWithoutToken() {
        client.post().uri("/api/v1/auth/login").exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo("POST /api/v1/auth/login null");
    }

    @Test
    void liveConnectionsReachJobServiceWithoutHeader() {
        client.get().uri("/api/v1/live").exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo("GET /api/v1/live null");
        client.get().uri("/api/v1/live/other").exchange().expectStatus().isUnauthorized();
    }

    @Test
    void forwardsValidTokenToService() {
        String header = "Bearer " + token(SIGNING_KEY, ISSUER, 60);

        client.get().uri("/api/v1/auth/me").header("Authorization", header).exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo("GET /api/v1/auth/me " + header);
    }

    @Test
    void allowsBrowserRequestsOnlyFromTheApp() {
        preflight("http://localhost:8081").expectStatus().isOk()
                .expectHeader().valueEquals("Access-Control-Allow-Origin", "http://localhost:8081");
        preflight("http://evil.example").expectStatus().isForbidden();
    }

    private WebTestClient.ResponseSpec preflight(String origin) {
        return client.options().uri("/api/v1/jobs/1/status")
                .header("Origin", origin)
                .header("Access-Control-Request-Method", "PATCH")
                .header("Access-Control-Request-Headers", "authorization,content-type")
                .exchange();
    }

    @Test
    void otherPathsNeedToken() {
        client.get().uri("/api/v1/unknown").exchange().expectStatus().isUnauthorized();
        getUnknown(token(SIGNING_KEY, ISSUER, 60)).expectStatus().isNotFound();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/companies", "/api/v1/job-requests", "/api/v1/offers", "/api/v1/jobs",
            "/api/v1/reviews"})
    void routesServiceRequestsOnlyWithToken(String path) {
        String header = "Bearer " + token(SIGNING_KEY, ISSUER, 60);

        client.post().uri(path).exchange().expectStatus().isUnauthorized();
        client.post().uri(path).header("Authorization", header).exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo("POST " + path + " " + header);
    }

    @Test
    void rejectsForgedExpiredAndForeignTokens() {
        getUnknown(token(newKey(), ISSUER, 60)).expectStatus().isUnauthorized();
        getUnknown(token(SIGNING_KEY, ISSUER, -120)).expectStatus().isUnauthorized();
        getUnknown(token(SIGNING_KEY, "someone-else", 60)).expectStatus().isUnauthorized();
    }

    private WebTestClient.ResponseSpec getUnknown(String token) {
        return client.get().uri("/api/v1/unknown").header("Authorization", "Bearer " + token).exchange();
    }

    private static String token(RSAKey key, String issuer, long secondsToLive) {
        try {
            Instant now = Instant.now();
            SignedJWT jwt = new SignedJWT(
                    new JWSHeader.Builder(JWSAlgorithm.RS256).build(),
                    new JWTClaimsSet.Builder().subject("1").issuer(issuer)
                            .issueTime(Date.from(now.minusSeconds(300)))
                            .expirationTime(Date.from(now.plusSeconds(secondsToLive))).build());
            jwt.sign(new RSASSASigner(key));
            return jwt.serialize();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static RSAKey newKey() {
        try {
            return new RSAKeyGenerator(2048).generate();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static HttpServer startAuthService() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            server.createContext("/.well-known/jwks.json",
                    exchange -> respond(exchange, new JWKSet(SIGNING_KEY.toPublicJWK()).toString()));
            server.createContext("/api/v1/", exchange -> respond(exchange, "%s %s %s".formatted(
                    exchange.getRequestMethod(), exchange.getRequestURI(),
                    exchange.getRequestHeaders().getFirst("Authorization"))));
            server.start();
            return server;
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static void respond(HttpExchange exchange, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(200, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
