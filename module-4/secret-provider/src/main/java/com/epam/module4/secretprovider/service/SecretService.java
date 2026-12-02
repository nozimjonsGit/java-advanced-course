package com.epam.module4.secretprovider.service;

import com.epam.module4.secretprovider.entity.Secret;
import com.epam.module4.secretprovider.exception.SecretNotFoundException;
import com.epam.module4.secretprovider.repository.SecretRepository;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Stores secrets and gives each one out once.
 */
@Service
public class SecretService {

    private static final Logger log = LoggerFactory.getLogger(SecretService.class);

    private final SecretRepository repository;
    private final SecretTokens tokens;
    private final Clock clock;

    public SecretService(SecretRepository repository, SecretTokens tokens, Clock clock) {
        this.repository = repository;
        this.tokens = tokens;
        this.clock = clock;
    }

    /**
     * Stores the secret and returns the token that opens it. The token itself is not stored.
     */
    @Transactional
    public String create(String content, String sender) {
        String token = tokens.generate();
        repository.save(new Secret(tokens.hash(token), content, sender, clock.instant()));
        log.info("{} created a secret", sender);
        return token;
    }

    @Transactional(readOnly = true)
    public boolean exists(String token) {
        return repository.existsByTokenHash(tokens.hash(token));
    }

    /**
     * Returns the secret and deletes it, so that the token cannot open it again.
     *
     * @throws SecretNotFoundException if the token opens no secret
     */
    @Transactional
    public String open(String token, String recipient) {
        Secret secret = repository.findWithLockByTokenHash(tokens.hash(token))
                .orElseThrow(SecretNotFoundException::new);
        repository.delete(secret);
        log.info("{} opened a secret that {} created", recipient, secret.getCreatedBy());
        return secret.getContent();
    }
}
