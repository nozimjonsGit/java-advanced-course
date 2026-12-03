package com.epam.module4.securityapp.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.epam.module4.securityapp.MutableClock;
import com.epam.module4.securityapp.config.LoginAttemptProperties;
import com.epam.module4.securityapp.dto.BlockedUserResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

class LoginAttemptServiceTests {

    private static final Instant START = Instant.parse("2026-12-01T10:00:00Z");
    private static final Duration BLOCK_DURATION = Duration.ofMinutes(5);
    private static final String EMAIL = "user@example.com";

    private final MutableClock clock = new MutableClock(START);
    private final LoginAttemptService service = serviceTracking(10_000);

    @Test
    void allowsThreeAttempts() {
        assertThat(service.tryAttempt(EMAIL)).isTrue();
        assertThat(service.tryAttempt(EMAIL)).isTrue();
        assertThat(service.tryAttempt(EMAIL)).isTrue();
    }

    @Test
    void doesNotBlockBeforeThirdFailure() {
        fail(EMAIL, 2);

        assertThat(service.isBlocked(EMAIL)).isFalse();
    }

    @Test
    void blocksAfterThirdFailure() {
        fail(EMAIL, 3);

        assertThat(service.isBlocked(EMAIL)).isTrue();
        assertThat(service.tryAttempt(EMAIL)).isFalse();
    }

    @Test
    void blocksOnlyTheFailingEmail() {
        fail(EMAIL, 3);

        assertThat(service.isBlocked("other@example.com")).isFalse();
    }

    @Test
    void successOfThirdAttemptLiftsBlock() {
        fail(EMAIL, 3);

        service.recordSuccess(EMAIL);

        assertThat(service.isBlocked(EMAIL)).isFalse();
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
    void attemptsWhileBlockedDoNotExtendBlock() {
        fail(EMAIL, 3);
        clock.advance(Duration.ofMinutes(4));

        assertThat(service.tryAttempt(EMAIL)).isFalse();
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
        service.tryAttempt("User@Example.com");
        service.tryAttempt(" user@example.com ");
        service.tryAttempt("USER@EXAMPLE.COM");

        assertThat(service.isBlocked(EMAIL)).isTrue();
    }

    @Test
    void doesNotCountEmailsLongerThanAnyRealEmail() {
        String tooLong = "a".repeat(250) + "@example.com";

        fail(tooLong, 3);

        assertThat(service.tryAttempt(tooLong)).isTrue();
        assertThat(service.trackedEmailCount()).isZero();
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
    void forgetsExpiredBlocksAndFailures() {
        fail(EMAIL, 3);
        fail("other@example.com", 1);
        assertThat(service.trackedEmailCount()).isEqualTo(2);

        clock.advance(BLOCK_DURATION);

        assertThat(service.trackedEmailCount()).isZero();
    }

    @Test
    void keepsCurrentBlocksWhenForgettingExpiredFailures() {
        fail("other@example.com", 1);
        clock.advance(Duration.ofMinutes(1));
        fail(EMAIL, 3);
        clock.advance(BLOCK_DURATION.minusMinutes(1));

        assertThat(service.trackedEmailCount()).isOne();
        assertThat(service.isBlocked(EMAIL)).isTrue();
    }

    @Test
    void remembersAtMostMaxTrackedEmails() {
        LoginAttemptService small = serviceTracking(2);

        for (int i = 0; i < 5; i++) {
            small.tryAttempt("user" + i + "@example.com");
        }

        assertThat(small.trackedEmailCount()).isLessThanOrEqualTo(2);
    }

    @Test
    void allowsOnlyThreeOfManyParallelAttempts() throws Exception {
        int threads = 16;
        CountDownLatch start = new CountDownLatch(1);
        List<Callable<Boolean>> attempts = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            attempts.add(() -> {
                start.await();
                return service.tryAttempt(EMAIL);
            });
        }

        int allowed = 0;
        try (ExecutorService executor = Executors.newFixedThreadPool(threads)) {
            List<Future<Boolean>> results = attempts.stream().map(executor::submit).toList();
            start.countDown();
            for (Future<Boolean> result : results) {
                allowed += result.get() ? 1 : 0;
            }
        }

        assertThat(allowed).isEqualTo(3);
    }

    private LoginAttemptService serviceTracking(int maxTrackedEmails) {
        return new LoginAttemptService(new LoginAttemptProperties(3, BLOCK_DURATION, maxTrackedEmails), clock);
    }

    /**
     * Makes attempts that never succeed, which is how failed logins look to the service.
     */
    private void fail(String email, int times) {
        for (int i = 0; i < times; i++) {
            service.tryAttempt(email);
        }
    }
}
