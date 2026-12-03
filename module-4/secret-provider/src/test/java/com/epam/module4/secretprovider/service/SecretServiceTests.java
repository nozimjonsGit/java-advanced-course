package com.epam.module4.secretprovider.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.epam.module4.secretprovider.TestcontainersConfiguration;
import com.epam.module4.secretprovider.entity.Secret;
import com.epam.module4.secretprovider.exception.SecretNotFoundException;
import com.epam.module4.secretprovider.repository.SecretRepository;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class SecretServiceTests {

    @Autowired
    private SecretService service;

    @Autowired
    private SecretRepository repository;

    @Autowired
    private PlatformTransactionManager transactionManager;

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
    void storesHashOfTokenEncryptedSecretAndSender() {
        String token = service.create("the password is swordfish", "alice@example.com");

        Secret stored = repository.findAll().getFirst();
        assertThat(stored.getTokenHash()).hasSize(64).isNotEqualTo(token);
        assertThat(new String(stored.getEncryptedContent(), StandardCharsets.ISO_8859_1)).doesNotContain("swordfish");
        assertThat(stored.getCreatedBy()).isEqualTo("alice@example.com");
        assertThat(stored.getCreatedAt()).isNotNull();
    }

    @Test
    void secondOpenAtSameTimeWaitsForFirstAndFindsNoSecret() throws Exception {
        String token = service.create("the password is swordfish", "alice@example.com");
        CountDownLatch firstHasLock = new CountDownLatch(1);
        CountDownLatch finishFirst = new CountDownLatch(1);
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            Future<String> first = executor.submit(() -> transaction.execute(status -> {
                String content = service.open(token, "bob@example.com");
                firstHasLock.countDown();
                awaitQuietly(finishFirst);
                return content;
            }));
            assertThat(firstHasLock.await(10, TimeUnit.SECONDS)).isTrue();

            Future<String> second = executor.submit(() -> service.open(token, "eve@example.com"));
            assertThatExceptionOfType(TimeoutException.class)
                    .as("the second open waits for the lock of the first")
                    .isThrownBy(() -> second.get(500, TimeUnit.MILLISECONDS));

            finishFirst.countDown();
            assertThat(first.get(10, TimeUnit.SECONDS)).isEqualTo("the password is swordfish");
            assertThatExceptionOfType(ExecutionException.class)
                    .isThrownBy(() -> second.get(10, TimeUnit.SECONDS))
                    .withCauseInstanceOf(SecretNotFoundException.class);
        }
    }

    private static void awaitQuietly(CountDownLatch latch) {
        try {
            latch.await(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while holding the lock on the secret", e);
        }
    }
}
