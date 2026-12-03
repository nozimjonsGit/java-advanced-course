package com.epam.module4.secretprovider.config;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNoException;

import java.net.URI;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class SecretPropertiesTests {

    private static final Duration DAY = Duration.ofDays(1);

    @Test
    void rejectsTtlThatIsNotPositive() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new SecretProperties(Duration.ZERO, DAY, null))
                .withMessage("app.secrets.ttl must be positive, but is PT0S");
    }

    @Test
    void rejectsCleanupIntervalThatIsNotPositive() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new SecretProperties(DAY, Duration.ofHours(-1), null))
                .withMessage("app.secrets.cleanup-interval must be positive, but is PT-1H");
    }

    @Test
    void rejectsBaseUrlThatIsNotHttp() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new SecretProperties(DAY, DAY, URI.create("secrets.example.com")))
                .withMessage("app.secrets.base-url must be an http or https URL, but is secrets.example.com");
    }

    @Test
    void acceptsMissingBaseUrl() {
        assertThatNoException().isThrownBy(() -> new SecretProperties(DAY, DAY, null));
    }
}
