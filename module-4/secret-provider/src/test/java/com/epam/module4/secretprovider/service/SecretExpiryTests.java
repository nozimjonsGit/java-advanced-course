package com.epam.module4.secretprovider.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.epam.module4.secretprovider.MutableClock;
import com.epam.module4.secretprovider.TestcontainersConfiguration;
import com.epam.module4.secretprovider.exception.SecretNotFoundException;
import com.epam.module4.secretprovider.repository.SecretRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.convention.TestBean;

/**
 * Secrets live for the default time to live of 7 days. The tests move the application's clock.
 */
@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class SecretExpiryTests {

    private static final Duration TTL = Duration.ofDays(7);
    private static final MutableClock CLOCK = new MutableClock(Instant.parse("2026-12-01T10:00:00Z"));

    @TestBean
    private Clock clock;

    @Autowired
    private SecretService service;

    @Autowired
    private SecretRepository repository;

    static Clock clock() {
        return CLOCK;
    }

    @BeforeEach
    void deleteSecrets() {
        repository.deleteAll();
    }

    @Test
    void opensSecretUntilItExpires() {
        String token = service.create("the password is swordfish", "alice@example.com");
        CLOCK.advance(TTL.minusSeconds(1));

        assertThat(service.exists(token)).isTrue();
        assertThat(service.open(token, "bob@example.com")).isEqualTo("the password is swordfish");
    }

    @Test
    void doesNotOpenExpiredSecretAndDeletesIt() {
        String token = service.create("the password is swordfish", "alice@example.com");
        CLOCK.advance(TTL);

        assertThat(service.exists(token)).isFalse();
        assertThatExceptionOfType(SecretNotFoundException.class)
                .isThrownBy(() -> service.open(token, "bob@example.com"));
        assertThat(repository.count()).isZero();
    }

    @Test
    void deletesOnlyExpiredSecrets() {
        service.create("old secret", "alice@example.com");
        CLOCK.advance(Duration.ofDays(1));
        String recent = service.create("recent secret", "alice@example.com");
        CLOCK.advance(TTL.minusDays(1));

        service.deleteExpired();

        assertThat(repository.count()).isOne();
        assertThat(service.open(recent, "bob@example.com")).isEqualTo("recent secret");
    }
}
