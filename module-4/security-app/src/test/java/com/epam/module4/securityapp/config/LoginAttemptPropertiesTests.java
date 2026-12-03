package com.epam.module4.securityapp.config;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class LoginAttemptPropertiesTests {

    private static final Duration FIVE_MINUTES = Duration.ofMinutes(5);

    @Test
    void rejectsMaxFailuresBelowOne() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new LoginAttemptProperties(0, FIVE_MINUTES, 100))
                .withMessage("app.login-attempts.max-failures must be at least 1, but is 0");
    }

    @Test
    void rejectsBlockDurationThatIsNotPositive() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new LoginAttemptProperties(3, Duration.ZERO, 100))
                .withMessage("app.login-attempts.block-duration must be positive, but is PT0S");
    }

    @Test
    void rejectsMaxTrackedEmailsBelowOne() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new LoginAttemptProperties(3, FIVE_MINUTES, 0))
                .withMessage("app.login-attempts.max-tracked-emails must be at least 1, but is 0");
    }
}
