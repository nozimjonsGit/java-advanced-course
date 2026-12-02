package com.epam.module4.secretprovider.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.epam.module4.secretprovider.TestcontainersConfiguration;
import com.epam.module4.secretprovider.entity.Secret;
import com.epam.module4.secretprovider.exception.SecretNotFoundException;
import com.epam.module4.secretprovider.repository.SecretRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class SecretServiceTests {

    @Autowired
    private SecretService service;

    @Autowired
    private SecretRepository repository;

    @BeforeEach
    void deleteSecrets() {
        repository.deleteAll();
    }

    @Test
    void opensSecretWithItsToken() {
        String token = service.create("the password is swordfish", "alice@example.com");

        assertThat(service.open(token, "bob@example.com")).isEqualTo("the password is swordfish");
    }

    @Test
    void opensSecretOnlyOnce() {
        String token = service.create("the password is swordfish", "alice@example.com");
        service.open(token, "bob@example.com");

        assertThatExceptionOfType(SecretNotFoundException.class)
                .isThrownBy(() -> service.open(token, "bob@example.com"));
    }

    @Test
    void deletesSecretWhenOpened() {
        String token = service.create("the password is swordfish", "alice@example.com");
        assertThat(service.exists(token)).isTrue();

        service.open(token, "bob@example.com");

        assertThat(service.exists(token)).isFalse();
        assertThat(repository.count()).isZero();
    }

    @Test
    void doesNotOpenSecretWithUnknownToken() {
        service.create("the password is swordfish", "alice@example.com");

        assertThatExceptionOfType(SecretNotFoundException.class)
                .isThrownBy(() -> service.open("unknown", "bob@example.com"));
        assertThat(repository.count()).isOne();
    }

    @Test
    void storesHashOfTokenAndSender() {
        String token = service.create("the password is swordfish", "alice@example.com");

        Secret stored = repository.findAll().getFirst();
        assertThat(stored.getTokenHash()).hasSize(64).isNotEqualTo(token);
        assertThat(stored.getCreatedBy()).isEqualTo("alice@example.com");
        assertThat(stored.getCreatedAt()).isNotNull();
    }
}
