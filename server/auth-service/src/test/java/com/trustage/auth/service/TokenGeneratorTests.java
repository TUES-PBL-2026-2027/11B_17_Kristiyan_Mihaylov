package com.trustage.auth.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TokenGeneratorTests {
    private final TokenGenerator tokenGenerator = new TokenGenerator();

    @Test
    void generatesUniqueUrlSafeTokens() {
        String first = tokenGenerator.generate();

        assertThat(first).matches("[A-Za-z0-9_-]{43}").isNotEqualTo(tokenGenerator.generate());
    }

    @Test
    void hashesWithSha256() {
        assertThat(tokenGenerator.hash("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }
}
