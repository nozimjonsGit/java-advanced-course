package com.epam.module4.secretprovider.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class SecretCipherTests {

    private static final String CONTENT = "the password is swordfish";

    private final SecretTokens tokens = new SecretTokens();
    private final SecretCipher cipher = new SecretCipher();
    private final String token = tokens.generate();

    @Test
    void decryptsWithSameToken() {
        byte[] encrypted = cipher.encrypt(CONTENT, token);

        assertThat(cipher.decrypt(encrypted, token)).isEqualTo(CONTENT);
    }

    @Test
    void keepsTextOutOfEncryptedBytes() {
        byte[] encrypted = cipher.encrypt(CONTENT, token);

        assertThat(new String(encrypted, StandardCharsets.ISO_8859_1)).doesNotContain("swordfish");
    }

    @Test
    void encryptsSameTextDifferentlyEachTime() {
        assertThat(cipher.encrypt(CONTENT, token)).isNotEqualTo(cipher.encrypt(CONTENT, token));
    }

    @Test
    void cannotDecryptWithAnotherToken() {
        byte[] encrypted = cipher.encrypt(CONTENT, token);

        assertThatIllegalStateException().isThrownBy(() -> cipher.decrypt(encrypted, tokens.generate()));
    }

    @Test
    void detectsChangedBytes() {
        byte[] encrypted = cipher.encrypt(CONTENT, token);
        encrypted[encrypted.length - 1] ^= 1;

        assertThatIllegalStateException().isThrownBy(() -> cipher.decrypt(encrypted, token));
    }

    @Test
    void encryptsTextOutsideAscii() {
        byte[] encrypted = cipher.encrypt("пароль: ключ 🔑", token);

        assertThat(cipher.decrypt(encrypted, token)).isEqualTo("пароль: ключ 🔑");
    }
}
