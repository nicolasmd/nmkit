package com.aiplatform.middleware.domain.security;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Failed logins for one key (an email or an IP address) within a time window.
 *
 * <p>When the number of failures reaches the limit within the window, the key
 * is locked for a while; the counter then starts again from zero. A failure
 * after the window has elapsed opens a new window.
 */
public final class LoginAttemptCounter {

    private final LoginAttemptKeyType keyType;
    private final String key;
    private int failureCount;
    private Instant windowStartedAt;
    private Instant lockedUntil;
    private Instant updatedAt;

    private LoginAttemptCounter(
        LoginAttemptKeyType keyType,
        String key,
        int failureCount,
        Instant windowStartedAt,
        Instant lockedUntil,
        Instant updatedAt
    ) {
        this.keyType = Objects.requireNonNull(keyType);
        this.key = Objects.requireNonNull(key);
        this.updatedAt = Objects.requireNonNull(updatedAt);
        if (failureCount < 0) {
            throw new IllegalArgumentException("Failure count cannot be negative");
        }
        if (failureCount > 0 && windowStartedAt == null) {
            throw new IllegalArgumentException("A counted failure needs a window start");
        }
        this.failureCount = failureCount;
        this.windowStartedAt = windowStartedAt;
        this.lockedUntil = lockedUntil;
    }

    /** Counter without any failure. */
    public static LoginAttemptCounter start(LoginAttemptKeyType keyType, String key, Instant now) {
        return new LoginAttemptCounter(keyType, key, 0, null, null, now);
    }

    public static LoginAttemptCounter reconstitute(
        LoginAttemptKeyType keyType,
        String key,
        int failureCount,
        Instant windowStartedAt,
        Instant lockedUntil,
        Instant updatedAt
    ) {
        return new LoginAttemptCounter(keyType, key, failureCount, windowStartedAt, lockedUntil, updatedAt);
    }

    public boolean isLocked(Instant now) {
        return lockedUntil != null && now.isBefore(lockedUntil);
    }

    /** Time left before the key is unlocked; empty if it is not locked. */
    public Optional<Duration> remainingLock(Instant now) {
        return isLocked(now) ? Optional.of(Duration.between(now, lockedUntil)) : Optional.empty();
    }

    /**
     * Counts a failed login.
     *
     * @return {@code true} if this failure locked the key
     */
    public boolean recordFailure(Instant now, int maxFailures, Duration window, Duration lockDuration) {
        Objects.requireNonNull(now);
        Objects.requireNonNull(window);
        Objects.requireNonNull(lockDuration);
        if (maxFailures < 1) {
            throw new IllegalArgumentException("Max failures must be at least 1");
        }

        // Already locked: the attempt was refused before checking the password
        if (isLocked(now)) {
            return false;
        }

        if (windowStartedAt == null || !now.isBefore(windowStartedAt.plus(window))) {
            failureCount = 0;
            windowStartedAt = now;
        }

        failureCount++;
        updatedAt = now;

        if (failureCount >= maxFailures) {
            lockedUntil = now.plus(lockDuration);
            failureCount = 0;
            windowStartedAt = null;
            return true;
        }
        return false;
    }

    /** Forgets the failures and lifts the lock. */
    public void reset(Instant now) {
        Objects.requireNonNull(now);
        failureCount = 0;
        windowStartedAt = null;
        lockedUntil = null;
        updatedAt = now;
    }

    public LoginAttemptKeyType getKeyType() { return keyType; }
    public String getKey() { return key; }
    public int getFailureCount() { return failureCount; }
    public Optional<Instant> getWindowStartedAt() { return Optional.ofNullable(windowStartedAt); }
    public Optional<Instant> getLockedUntil() { return Optional.ofNullable(lockedUntil); }
    public Instant getUpdatedAt() { return updatedAt; }
}
