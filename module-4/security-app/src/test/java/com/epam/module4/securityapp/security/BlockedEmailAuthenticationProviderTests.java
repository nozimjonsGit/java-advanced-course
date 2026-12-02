package com.epam.module4.securityapp.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.epam.module4.securityapp.MutableClock;
import com.epam.module4.securityapp.config.LoginAttemptProperties;
import com.epam.module4.securityapp.service.LoginAttemptService;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.TestingAuthenticationProvider;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

class BlockedEmailAuthenticationProviderTests {

    private final LoginAttemptService loginAttempts = new LoginAttemptService(
            new LoginAttemptProperties(1, Duration.ofMinutes(5)),
            new MutableClock(Instant.parse("2026-12-01T10:00:00Z")));
    private final BlockedEmailAuthenticationProvider provider =
            new BlockedEmailAuthenticationProvider(new TestingAuthenticationProvider(), loginAttempts);

    @Test
    void passesEmailThatIsNotBlockedToDelegate() {
        Authentication login = new TestingAuthenticationToken("user@example.com", "password", List.of());

        assertThat(provider.authenticate(login)).isSameAs(login);
    }

    @Test
    void rejectsBlockedEmailWithoutAskingDelegate() {
        loginAttempts.recordFailure("user@example.com");
        Authentication login = new TestingAuthenticationToken("user@example.com", "password", List.of());

        assertThatExceptionOfType(LockedException.class).isThrownBy(() -> provider.authenticate(login));
    }

    @Test
    void supportsWhatDelegateSupports() {
        assertThat(provider.supports(TestingAuthenticationToken.class)).isTrue();
        assertThat(provider.supports(UsernamePasswordAuthenticationToken.class)).isFalse();
    }
}
