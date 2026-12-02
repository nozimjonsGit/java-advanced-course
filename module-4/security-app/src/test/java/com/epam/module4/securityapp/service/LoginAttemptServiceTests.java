package com.epam.module4.securityapp.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.epam.module4.securityapp.MutableClock;
import com.epam.module4.securityapp.config.LoginAttemptProperties;
import com.epam.module4.securityapp.dto.BlockedUserResponse;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class LoginAttemptServiceTests {

    private static final Instant START = Instant.parse("2026-12-01T10:00:00Z");
    private static final Duration BLOCK_DURATION = Duration.ofMinutes(5);
    private static final String EMAIL = "user@example.com";

    private final MutableClock clock = new MutableClock(START);
    private final LoginAttemptService service =
            new LoginAttemptService(new LoginAttemptProperties(3, BLOCK_DURATION), clock);

    @Test
    void doesNotBlockBeforeThirdFailure() {
        fail(EMAIL, 2);

        assertThat(service.isBlocked(EMAIL)).isFalse();
    }

    @Test
    void blocksAfterThirdFailure() {
        fail(EMAIL, 3);

        assertThat(service.isBlocked(EMAIL)).isTrue();
    }

    @Test
    void blocksOnlyTheFailingEmail() {
        fail(EMAIL, 3);

        assertThat(service.isBlocked("other@example.com")).isFalse();
    }

    @Test
    void unblocksWhenBlockDurationHasPassed() {
        fail(EMAIL, 3);

        clock.advance(BLOCK_DURATION.minusSeconds(1));
        assertThat(service.isBlocked(EMAIL)).isTrue();

        clock.advance(Duration.ofSeconds(1));
        assertThat(service.isBlocked(EMAIL)).isFalse();
    }

    @Test
    void countsAgainFromOneAfterBlockEnds() {
        fail(EMAIL, 3);
        clock.advance(BLOCK_DURATION);

        fail(EMAIL, 2);

        assertThat(service.isBlocked(EMAIL)).isFalse();
    }

    @Test
    void failuresWhileBlockedDoNotExtendBlock() {
        fail(EMAIL, 3);
        clock.advance(Duration.ofMinutes(4));

        fail(EMAIL, 1);
        clock.advance(Duration.ofMinutes(1));

        assertThat(service.isBlocked(EMAIL)).isFalse();
    }

    @Test
    void successForgetsFailures() {
        fail(EMAIL, 2);
        service.recordSuccess(EMAIL);
        fail(EMAIL, 2);

        assertThat(service.isBlocked(EMAIL)).isFalse();
    }

    @Test
    void forgetsFailuresOlderThanBlockDuration() {
        fail(EMAIL, 2);
        clock.advance(BLOCK_DURATION);

        fail(EMAIL, 1);

        assertThat(service.isBlocked(EMAIL)).isFalse();
    }

    @Test
    void comparesEmailsIgnoringCaseAndWhitespace() {
        service.recordFailure("User@Example.com");
        service.recordFailure(" user@example.com ");
        service.recordFailure("USER@EXAMPLE.COM");

        assertThat(service.isBlocked(EMAIL)).isTrue();
    }

    @Test
    void listsBlockedEmailsSortedByEmailWithEndOfBlock() {
        fail("zoe@example.com", 3);
        clock.advance(Duration.ofMinutes(1));
        fail("adam@example.com", 3);
        fail("eve@example.com", 2);

        assertThat(service.blockedUsers()).containsExactly(
                new BlockedUserResponse("adam@example.com", START.plus(Duration.ofMinutes(6))),
                new BlockedUserResponse("zoe@example.com", START.plus(BLOCK_DURATION)));
    }

    @Test
    void doesNotListExpiredBlocks() {
        fail(EMAIL, 3);
        clock.advance(BLOCK_DURATION);

        assertThat(service.blockedUsers()).isEmpty();
    }

    @Test
    void removingExpiredEntriesKeepsCurrentBlocks() {
        fail(EMAIL, 3);
        fail("other@example.com", 1);
        clock.advance(Duration.ofMinutes(1));

        service.removeExpired();

        assertThat(service.isBlocked(EMAIL)).isTrue();
    }

    private void fail(String email, int times) {
        for (int i = 0; i < times; i++) {
            service.recordFailure(email);
        }
    }
}
