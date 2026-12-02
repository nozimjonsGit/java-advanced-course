package com.epam.module4.securityapp.config;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class LoginAttemptPropertiesTests {

    @Test
    void rejectsMaxFailuresBelowOne() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new LoginAttemptProperties(0, Duration.ofMinutes(5)))
                .withMessage("app.login-attempts.max-failures must be at least 1, but is 0");
    }

    @Test
    void rejectsBlockDurationThatIsNotPositive() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new LoginAttemptProperties(3, Duration.ZERO))
                .withMessage("app.login-attempts.block-duration must be positive, but is PT0S");
    }
}
