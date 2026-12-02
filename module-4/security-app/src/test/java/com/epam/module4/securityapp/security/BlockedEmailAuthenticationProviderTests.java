package com.epam.module4.securityapp.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.epam.module4.securityapp.MutableClock;
import com.epam.module4.securityapp.config.LoginAttemptProperties;
import com.epam.module4.securityapp.service.LoginAttemptService;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.TestingAuthenticationProvider;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;

class BlockedEmailAuthenticationProviderTests {

    private static final String EMAIL = "user@example.com";
    private static final Authentication LOGIN = new TestingAuthenticationToken(EMAIL, "password", List.of());

    private final LoginAttemptService loginAttempts = new LoginAttemptService(
            new LoginAttemptProperties(2, Duration.ofMinutes(5), 100),
            new MutableClock(Instant.parse("2026-12-01T10:00:00Z")));

    @Test
    void returnsWhatDelegateAuthenticates() {
        BlockedEmailAuthenticationProvider provider = guarding(new TestingAuthenticationProvider());

        assertThat(provider.authenticate(LOGIN)).isSameAs(LOGIN);
    }

    @Test
    void successForgetsFailures() {
        failLogin();
        guarding(new TestingAuthenticationProvider()).authenticate(LOGIN);

        assertThatExceptionOfType(BadCredentialsException.class)
                .isThrownBy(() -> guarding(wrongPassword()).authenticate(LOGIN));
    }

    @Test
    void reportsFailureBeforeLimitAsWrongPassword() {
        assertThatExceptionOfType(BadCredentialsException.class)
                .isThrownBy(() -> guarding(wrongPassword()).authenticate(LOGIN));
    }

    @Test
    void reportsFailureThatReachesLimitAsBlock() {
        failLogin();

        assertThatExceptionOfType(LockedException.class)
                .isThrownBy(() -> guarding(wrongPassword()).authenticate(LOGIN))
                .withCauseInstanceOf(BadCredentialsException.class);
    }

    @Test
    void rejectsBlockedEmailWithoutAskingDelegate() {
        failLogin();
        failLogin();
        AuthenticationProvider mustNotBeCalled = new TestingAuthenticationProvider() {
            @Override
            public @NonNull Authentication authenticate(@NonNull Authentication authentication) {
                throw new AssertionError("The password of a blocked email must not be checked");
            }
        };

        assertThatExceptionOfType(LockedException.class)
                .isThrownBy(() -> guarding(mustNotBeCalled).authenticate(LOGIN))
                .withNoCause();
    }

    @Test
    void doesNotCountLoginThatDelegateCannotHandleAsSuccess() {
        failLogin();
        AuthenticationProvider cannotHandle = new AuthenticationProvider() {
            @Override
            public @Nullable Authentication authenticate(@NonNull Authentication authentication) {
                return null;
            }

            @Override
            public boolean supports(@NonNull Class<?> authentication) {
                return true;
            }
        };

        assertThat(guarding(cannotHandle).authenticate(LOGIN)).isNull();
        assertThatExceptionOfType(LockedException.class)
                .isThrownBy(() -> guarding(wrongPassword()).authenticate(LOGIN));
    }

    @Test
    void supportsWhatDelegateSupports() {
        BlockedEmailAuthenticationProvider provider = guarding(new TestingAuthenticationProvider());

        assertThat(provider.supports(TestingAuthenticationToken.class)).isTrue();
        assertThat(provider.supports(UsernamePasswordAuthenticationToken.class)).isFalse();
    }

    private void failLogin() {
        assertThatExceptionOfType(AuthenticationException.class)
                .isThrownBy(() -> guarding(wrongPassword()).authenticate(LOGIN));
    }

    private BlockedEmailAuthenticationProvider guarding(AuthenticationProvider delegate) {
        return new BlockedEmailAuthenticationProvider(delegate, loginAttempts);
    }

    private static AuthenticationProvider wrongPassword() {
        return new TestingAuthenticationProvider() {
            @Override
            public @NonNull Authentication authenticate(@NonNull Authentication authentication) {
                throw new BadCredentialsException("Wrong password");
            }
        };
    }
}
