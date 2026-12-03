package com.epam.module4.securityapp.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.epam.module4.securityapp.MutableClock;
import com.epam.module4.securityapp.dto.InfoResponse;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class InfoServiceTests {

    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-01T10:00:00Z"));
    private final InfoService service = new InfoService(clock);

    @Test
    void describesRunningApplication() {
        clock.advance(Duration.ofSeconds(90));

        InfoResponse info = service.info();

        assertThat(info.application()).isEqualTo("MVC application");
        assertThat(info.javaVersion()).isEqualTo(Runtime.version().toString());
        assertThat(info.availableProcessors()).isPositive();
        assertThat(info.usedMemoryMegabytes()).isNotNegative();
        assertThat(info.uptimeSeconds()).isEqualTo(90);
    }
}
