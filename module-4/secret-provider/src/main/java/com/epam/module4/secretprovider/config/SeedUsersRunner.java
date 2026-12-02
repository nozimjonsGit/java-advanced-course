package com.epam.module4.secretprovider.config;

import com.epam.module4.secretprovider.config.SecurityProperties.SeedUser;
import com.epam.module4.secretprovider.entity.AppUser;
import com.epam.module4.secretprovider.entity.Emails;
import com.epam.module4.secretprovider.repository.AppUserRepository;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates the configured users on startup. Existing users are left unchanged.
 */
@Component
public class SeedUsersRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedUsersRunner.class);

    private final SecurityProperties properties;
    private final AppUserRepository repository;
    private final PasswordEncoder passwordEncoder;

    public SeedUsersRunner(
            SecurityProperties properties, AppUserRepository repository, PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(@NonNull ApplicationArguments args) {
        for (SeedUser seedUser : properties.seedUsers()) {
            if (!repository.existsByEmail(Emails.normalize(seedUser.email()))) {
                repository.save(new AppUser(
                        seedUser.email(), passwordEncoder.encode(seedUser.password()), seedUser.permissions()));
                log.info("Created user '{}' with permissions {}", seedUser.email(), seedUser.permissions());
            }
        }
    }
}
