package com.epam.module4.securityapp.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.epam.module4.securityapp.TestcontainersConfiguration;
import com.epam.module4.securityapp.entity.AppUser;
import com.epam.module4.securityapp.repository.AppUserRepository;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class PasswordStorageTests {

    @Autowired
    private AppUserRepository repository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void storesSaltedBcryptHashInsteadOfPassword() {
        AppUser reader = repository.findByEmail("reader@example.com").orElseThrow();

        assertThat(reader.getPasswordHash())
                .startsWith("{bcrypt}$2a$10$")
                .doesNotContain("reader-password");
        assertThat(passwordEncoder.matches("reader-password", reader.getPasswordHash())).isTrue();
    }

    @Test
    void samePasswordGetsDifferentHashForEachUser() {
        AppUser first = saveUserWithPassword("same-password");
        AppUser second = saveUserWithPassword("same-password");

        assertThat(first.getPasswordHash()).isNotEqualTo(second.getPasswordHash());
        assertThat(passwordEncoder.matches("same-password", first.getPasswordHash())).isTrue();
        assertThat(passwordEncoder.matches("same-password", second.getPasswordHash())).isTrue();
    }

    private AppUser saveUserWithPassword(String password) {
        String email = "user-" + UUID.randomUUID() + "@example.com";
        return repository.save(new AppUser(email, passwordEncoder.encode(password), Set.of()));
    }
}
