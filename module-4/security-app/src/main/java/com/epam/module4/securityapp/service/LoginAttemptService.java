package com.epam.module4.securityapp.service;

import com.epam.module4.securityapp.config.LoginAttemptProperties;
import com.epam.module4.securityapp.dto.BlockedUserResponse;
import com.epam.module4.securityapp.entity.Emails;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Expiry;
import com.github.benmanes.caffeine.cache.Ticker;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Counts login attempts per email and blocks an email after too many failed ones in a row.
 *
 * <p>An attempt counts as failed from the moment it starts until it succeeds, so that attempts
 * made in parallel cannot get past the limit while their passwords are being checked. A failed
 * attempt is remembered for the block duration, so the failures that block an email must each come
 * within that time of the one before. A successful login forgets them.
 *
 * <p>The counts are kept in memory, for at most {@link LoginAttemptProperties#maxTrackedEmails()}
 * emails, and are lost when the application restarts. Emails longer than any real email are not
 * counted: no user can have one, so they cannot be used to guess a password.
 */
@Service
public class LoginAttemptService {

    private static final Logger log = LoggerFactory.getLogger(LoginAttemptService.class);

    private final Cache<String, FailedLogins> failedLoginsByEmail;
    private final LoginAttemptProperties properties;
    private final Clock clock;

    public LoginAttemptService(LoginAttemptProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
        this.failedLoginsByEmail = Caffeine.newBuilder()
                .maximumSize(properties.maxTrackedEmails())
                .expireAfter(new ExpireAt())
                .ticker(clockTicker(clock))
                // Evicts on the calling thread, which keeps the size predictable in tests
                .executor(Runnable::run)
                .build();
    }

    /**
     * Counts an attempt to log in, before its password is checked.
     *
     * @return {@code false} if the email is blocked, and the attempt must be rejected
     */
    public boolean tryAttempt(String email) {
        String key = Emails.normalize(email);
        if (key.length() > Emails.MAX_LENGTH) {
            return true;
        }
        Instant now = clock.instant();
        AtomicBoolean allowed = new AtomicBoolean(true);
        failedLoginsByEmail.asMap().compute(key, (ignored, current) -> {
            if (current != null && current.isBlockedAt(now)) {
                allowed.set(false);
                return current;
            }
            return nextFailure(key, current, now);
        });
        return allowed.get();
    }

    public void recordSuccess(String email) {
        failedLoginsByEmail.invalidate(Emails.normalize(email));
    }

    public boolean isBlocked(String email) {
        FailedLogins failedLogins = failedLoginsByEmail.getIfPresent(Emails.normalize(email));
        return failedLogins != null && failedLogins.isBlockedAt(clock.instant());
    }

    /**
     * Returns the emails that are blocked now, sorted by email.
     */
    public List<BlockedUserResponse> blockedUsers() {
        Instant now = clock.instant();
        return failedLoginsByEmail.asMap().entrySet().stream()
                .filter(entry -> entry.getValue().isBlockedAt(now))
                .map(entry -> new BlockedUserResponse(entry.getKey(), entry.getValue().expiresAt()))
                .sorted(Comparator.comparing(BlockedUserResponse::email))
                .toList();
    }

    /**
     * Returns how many emails have failed logins remembered, after forgetting the expired ones.
     */
    long trackedEmailCount() {
        failedLoginsByEmail.cleanUp();
        return failedLoginsByEmail.estimatedSize();
    }

    private FailedLogins nextFailure(String email, FailedLogins current, Instant now) {
        int count = current == null ? 1 : current.count() + 1;
        Instant expiresAt = now.plus(properties.blockDuration());
        if (count < properties.maxFailures()) {
            return new FailedLogins(count, expiresAt, false);
        }
        log.warn("Blocked {} until {} after {} failed logins", email, expiresAt, count);
        return new FailedLogins(count, expiresAt, true);
    }

    /**
     * Lets the cache tell time with the same clock as the blocks, so that tests can move both.
     */
    private static Ticker clockTicker(Clock clock) {
        return () -> {
            Instant now = clock.instant();
            return now.getEpochSecond() * 1_000_000_000L + now.getNano();
        };
    }

    /**
     * @param expiresAt when the block ends, or, if not blocked, when the failures are forgotten
     */
    private record FailedLogins(int count, Instant expiresAt, boolean blocked) {

        boolean isBlockedAt(Instant now) {
            return blocked && now.isBefore(expiresAt);
        }
    }

    /**
     * Drops each entry from the cache when it expires: when its block ends, or when its failures
     * are forgotten.
     */
    private final class ExpireAt implements Expiry<String, FailedLogins> {

        @Override
        public long expireAfterCreate(
                @NonNull String email, @NonNull FailedLogins failedLogins, long currentTime) {
            return Math.max(0, Duration.between(clock.instant(), failedLogins.expiresAt()).toNanos());
        }

        @Override
        public long expireAfterUpdate(
                @NonNull String email, @NonNull FailedLogins failedLogins, long currentTime, long currentDuration) {
            return expireAfterCreate(email, failedLogins, currentTime);
        }

        @Override
        public long expireAfterRead(
                @NonNull String email, @NonNull FailedLogins failedLogins, long currentTime, long currentDuration) {
            return currentDuration;
        }
    }
}
