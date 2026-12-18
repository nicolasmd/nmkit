package com.aiplatform.middleware.application.service.security;

import com.aiplatform.middleware.application.port.out.audit.AuditLog;
import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.audit.AuditEvent;
import com.aiplatform.middleware.domain.audit.AuditTargetType;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import com.aiplatform.middleware.application.port.in.user.TooManyLoginAttemptsException;
import com.aiplatform.middleware.application.port.in.user.login.LoginThrottleUseCase;
import com.aiplatform.middleware.application.port.out.security.LoginAttemptRepository;
import com.aiplatform.middleware.domain.security.LoginAttemptCounter;
import com.aiplatform.middleware.domain.security.LoginAttemptKeyType;

/**
 * Counts failed logins per email and per IP address and locks them for a
 * while once the limit is reached.
 * <p>
 * The email key is the address as typed (normalized), whether an account
 * exists or not: an unknown address is locked the same way, so the lock does
 * not reveal which emails have an account.
 */
public class LoginThrottleService implements LoginThrottleUseCase {

    /** Column size of the key in the database. */
    private static final int MAX_KEY_LENGTH = 255;
    private static final String UNKNOWN_IP = "unknown";

    private final LoginAttemptRepository repository;
    private final Clock clock;
    private final LoginThrottleSettings settings;
    private final AuditLog auditLog;

    public LoginThrottleService(
        LoginAttemptRepository repository,
        Clock clock,
        LoginThrottleSettings settings,
        AuditLog auditLog
    ) {
        this.repository = Objects.requireNonNull(repository);
        this.clock = Objects.requireNonNull(clock);
        this.settings = Objects.requireNonNull(settings);
        this.auditLog = Objects.requireNonNull(auditLog);
    }

    @Override
    public void ensureAllowed(String email, String ipAddress) {
        Instant now = clock.instant();

        Optional<Duration> longestLock = Stream.of(
                repository.find(LoginAttemptKeyType.ACCOUNT, accountKey(email)),
                repository.find(LoginAttemptKeyType.IP, ipKey(ipAddress))
            )
            .flatMap(Optional::stream)
            .flatMap(counter -> counter.remainingLock(now).stream())
            .max(Duration::compareTo);

        if (longestLock.isPresent()) {
            throw new TooManyLoginAttemptsException(roundUpToSeconds(longestLock.get()));
        }
    }

    @Override
    public void recordFailure(String email, String ipAddress) {
        Instant now = clock.instant();

        // Always in this order (account, then IP): concurrent logins lock rows in the same order
        countFailure(LoginAttemptKeyType.ACCOUNT, accountKey(email), settings.maxFailuresPerAccount(), now);
        countFailure(LoginAttemptKeyType.IP, ipKey(ipAddress), settings.maxFailuresPerIp(), now);
    }

    @Override
    public void recordSuccess(String email) {
        // The IP counter is kept: an attacker must not unlock it with their own account
        reset(email);
    }

    /** Forgets the failures and lifts the lock of the email (password reset, successful login). */
    public void reset(String email) {
        String key = accountKey(email);

        // No row written for the (usual) case where there is nothing to forget
        boolean hasState = repository.find(LoginAttemptKeyType.ACCOUNT, key)
            .filter(counter -> counter.getFailureCount() > 0 || counter.getLockedUntil().isPresent())
            .isPresent();
        if (!hasState) {
            return;
        }

        Instant now = clock.instant();
        LoginAttemptCounter counter = repository.lockOrCreate(LoginAttemptKeyType.ACCOUNT, key, now);
        counter.reset(now);
        repository.save(counter);
    }

    private void countFailure(LoginAttemptKeyType keyType, String key, int maxFailures, Instant now) {
        LoginAttemptCounter counter = repository.lockOrCreate(keyType, key, now);
        boolean justLocked = counter.recordFailure(now, maxFailures, settings.failureWindow(), settings.lockDuration());
        repository.save(counter);

        // Once per lock, not for each refused attempt during the lock
        if (justLocked) {
            auditLog.record(AuditEvent.record(
                now, null, AuditAction.LOGIN_LOCKED, AuditTargetType.LOGIN, key,
                Map.of(
                    "keyType", keyType.name(),
                    "lockSeconds", Long.toString(settings.lockDuration().toSeconds()))));
        }
    }

    static String accountKey(String email) {
        String normalized = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        return truncate(normalized);
    }

    static String ipKey(String ipAddress) {
        return ipAddress == null || ipAddress.isBlank() ? UNKNOWN_IP : truncate(ipAddress.trim());
    }

    private static String truncate(String value) {
        return value.length() <= MAX_KEY_LENGTH ? value : value.substring(0, MAX_KEY_LENGTH);
    }

    private static Duration roundUpToSeconds(Duration duration) {
        long seconds = duration.toSeconds() + (duration.toNanosPart() > 0 ? 1 : 0);
        return Duration.ofSeconds(Math.max(1, seconds));
    }
}
