package com.epam.module4.secretprovider.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SecretTokensTests {

    private final SecretTokens tokens = new SecretTokens();

    @Test
    void generatesUrlSafeTokensOf256Bits() {
        assertThat(tokens.generate()).matches("[A-Za-z0-9_-]{43}");
    }

    @Test
    void generatesDifferentTokens() {
        Set<String> generated = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            generated.add(tokens.generate());
        }

        assertThat(generated).hasSize(1000);
    }

    @Test
    void hashesTokenWithSha256() {
        assertThat(tokens.hash("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }
}
