package com.epam.module4.securityapp.service;

import com.epam.module4.securityapp.dto.InfoResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Service;

/**
 * Collects statistics about the running application.
 */
@Service
public class InfoService {

    static final String APPLICATION = "MVC application";
    private static final long BYTES_PER_MEGABYTE = 1024 * 1024;

    private final Clock clock;
    private final Instant startedAt;

    public InfoService(Clock clock) {
        this.clock = clock;
        this.startedAt = clock.instant();
    }

    public InfoResponse info() {
        Runtime runtime = Runtime.getRuntime();
        long usedMemory = runtime.totalMemory() - runtime.freeMemory();
        return new InfoResponse(
                APPLICATION,
                Runtime.version().toString(),
                runtime.availableProcessors(),
                usedMemory / BYTES_PER_MEGABYTE,
                Duration.between(startedAt, clock.instant()).toSeconds());
    }
}
