package com.epam.module4.secretprovider.service;

import com.epam.module4.secretprovider.config.SecretProperties;
import com.epam.module4.secretprovider.entity.Secret;
import com.epam.module4.secretprovider.exception.SecretNotFoundException;
import com.epam.module4.secretprovider.repository.SecretRepository;
import java.time.Clock;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Stores secrets and gives each one out once, until it expires.
 */
@Service
public class SecretService {

    private static final Logger log = LoggerFactory.getLogger(SecretService.class);

    private final SecretRepository repository;
    private final SecretTokens tokens;
    private final SecretCipher cipher;
    private final SecretProperties properties;
    private final Clock clock;

    public SecretService(
            SecretRepository repository,
            SecretTokens tokens,
            SecretCipher cipher,
            SecretProperties properties,
            Clock clock) {
        this.repository = repository;
        this.tokens = tokens;
        this.cipher = cipher;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Stores the secret, encrypted, and returns the token that opens it. The token itself is not
     * stored.
     */
    @Transactional
    public String create(String content, String sender) {
        String token = tokens.generate();
        repository.save(new Secret(tokens.hash(token), cipher.encrypt(content, token), sender, clock.instant()));
        log.info("{} created a secret", sender);
        return token;
    }

    @Transactional(readOnly = true)
    public boolean exists(String token) {
        Instant createdAfter = clock.instant().minus(properties.ttl());
        return repository.existsByTokenHashAndCreatedAtAfter(tokens.hash(token), createdAfter);
    }

    /**
     * Returns the secret and deletes it, so that the token cannot open it again.
     *
     * @throws SecretNotFoundException if the token opens no secret, or its secret has expired
     */
    @Transactional(noRollbackFor = SecretNotFoundException.class)
    public String open(String token, String recipient) {
        Secret secret = repository.findWithLockByTokenHash(tokens.hash(token))
                .orElseThrow(SecretNotFoundException::new);
        repository.delete(secret);
        if (secret.isExpiredAt(clock.instant(), properties.ttl())) {
            throw new SecretNotFoundException();
        }
        log.info("{} opened a secret that {} created", recipient, secret.getCreatedBy());
        return cipher.decrypt(secret.getEncryptedContent(), token);
    }

    /**
     * Deletes the secrets that were not opened within their time to live.
     */
    @Transactional
    public void deleteExpired() {
        int deleted = repository.deleteCreatedAtOrBefore(clock.instant().minus(properties.ttl()));
        if (deleted > 0) {
            log.info("Deleted {} secrets that were not opened within {}", deleted, properties.ttl());
        }
    }
}
