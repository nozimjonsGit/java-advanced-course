package com.epam.module4.securityapp.service;

import com.epam.module4.securityapp.config.LoginAttemptProperties;
import com.epam.module4.securityapp.dto.BlockedUserResponse;
import com.epam.module4.securityapp.entity.Emails;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Counts failed logins per email and blocks an email after too many of them in a row.
 *
 * <p>A failed login is remembered for the block duration, so the failures that block an email must
 * each come within that time of the one before. A successful login forgets them. The counts are
 * kept in memory, so they are lost when the application restarts.
 */
@Service
public class LoginAttemptService {

    private static final Logger log = LoggerFactory.getLogger(LoginAttemptService.class);

    private final Map<String, FailedLogins> failedLoginsByEmail = new ConcurrentHashMap<>();
    private final LoginAttemptProperties properties;
    private final Clock clock;

    public LoginAttemptService(LoginAttemptProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    public void recordFailure(String email) {
        Instant now = clock.instant();
        failedLoginsByEmail.compute(Emails.normalize(email), (key, current) -> nextFailure(key, current, now));
    }

    public void recordSuccess(String email) {
        failedLoginsByEmail.remove(Emails.normalize(email));
    }

    public boolean isBlocked(String email) {
        FailedLogins failedLogins = failedLoginsByEmail.get(Emails.normalize(email));
        return failedLogins != null && failedLogins.isBlockedAt(clock.instant());
    }

    /**
     * Returns the emails that are blocked now, sorted by email.
     */
    public List<BlockedUserResponse> blockedUsers() {
        Instant now = clock.instant();
        return failedLoginsByEmail.entrySet().stream()
                .filter(entry -> entry.getValue().isBlockedAt(now))
                .map(entry -> new BlockedUserResponse(entry.getKey(), entry.getValue().expiresAt()))
                .sorted(Comparator.comparing(BlockedUserResponse::email))
                .toList();
    }

    /**
     * Forgets blocks and failures that have expired, so that the map does not keep growing.
     */
    @Scheduled(fixedDelayString = "${app.login-attempts.cleanup-interval:1m}")
    public void removeExpired() {
        Instant now = clock.instant();
        failedLoginsByEmail.values().removeIf(failedLogins -> failedLogins.isExpiredAt(now));
    }

    private FailedLogins nextFailure(String email, FailedLogins current, Instant now) {
        if (current != null && current.isBlockedAt(now)) {
            return current;
        }
        int count = current == null || current.isExpiredAt(now) ? 1 : current.count() + 1;
        Instant expiresAt = now.plus(properties.blockDuration());
        if (count < properties.maxFailures()) {
            return new FailedLogins(count, expiresAt, false);
        }
        log.warn("Blocked {} until {} after {} failed logins", email, expiresAt, count);
        return new FailedLogins(count, expiresAt, true);
    }

    /**
     * @param expiresAt when the block ends, or, if not blocked, when the failures are forgotten
     */
    private record FailedLogins(int count, Instant expiresAt, boolean blocked) {

        boolean isBlockedAt(Instant now) {
            return blocked && now.isBefore(expiresAt);
        }

        boolean isExpiredAt(Instant now) {
            return !now.isBefore(expiresAt);
        }
    }
}
