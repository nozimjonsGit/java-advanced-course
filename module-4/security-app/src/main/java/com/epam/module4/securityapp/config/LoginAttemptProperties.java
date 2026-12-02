package com.epam.module4.securityapp.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param maxFailures   failed logins in a row that block an email
 * @param blockDuration how long an email stays blocked, and how long a failed login is remembered
 */
@ConfigurationProperties("app.login-attempts")
public record LoginAttemptProperties(
        @DefaultValue("3") int maxFailures,
        @DefaultValue("5m") Duration blockDuration) {

    public LoginAttemptProperties {
        if (maxFailures < 1) {
            throw new IllegalArgumentException(
                    "app.login-attempts.max-failures must be at least 1, but is " + maxFailures);
        }
        if (blockDuration.isNegative() || blockDuration.isZero()) {
            throw new IllegalArgumentException(
                    "app.login-attempts.block-duration must be positive, but is " + blockDuration);
        }
    }
}
