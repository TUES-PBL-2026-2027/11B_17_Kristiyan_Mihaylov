package com.trustage.auth;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.Key;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;

@TestConfiguration(proxyBeanMethods = false)
class TestcontainersConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer(DockerImageName.parse("postgres:18"));
    }

    // A throwaway key pair, so the tests do not depend on the local keys/ folder.
    @Bean
    DynamicPropertyRegistrar jwtKeys() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair keyPair = generator.generateKeyPair();
        Path privateKey = writePem("PRIVATE KEY", keyPair.getPrivate());
        Path publicKey = writePem("PUBLIC KEY", keyPair.getPublic());

        return registry -> {
            registry.add("app.jwt.private-key", () -> "file:" + privateKey);
            registry.add("app.jwt.public-key", () -> "file:" + publicKey);
        };
    }

    private static Path writePem(String type, Key key) throws IOException {
        Path file = Files.createTempFile("trustage-test-", ".pem");
        file.toFile().deleteOnExit();
        String body = Base64.getMimeEncoder().encodeToString(key.getEncoded());
        return Files.writeString(file, "-----BEGIN %s-----\n%s\n-----END %s-----\n".formatted(type, body, type));
    }

}
