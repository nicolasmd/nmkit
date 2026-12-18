package com.aiplatform.middleware.domain.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

class LoginAttemptCounterTest {

    private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");
    private static final Duration WINDOW = Duration.ofMinutes(15);
    private static final Duration LOCK = Duration.ofMinutes(15);

    private final LoginAttemptCounter counter =
        LoginAttemptCounter.start(LoginAttemptKeyType.ACCOUNT, "jane@acme.com", NOW);

    @Test
    void shouldStartUnlockedWithoutFailures() {
        assertThat(counter.getFailureCount()).isZero();
        assertThat(counter.isLocked(NOW)).isFalse();
        assertThat(counter.remainingLock(NOW)).isEmpty();
    }

    @Test
    void shouldLockWhenFailuresReachTheLimitWithinTheWindow() {
        for (int i = 0; i < 4; i++) {
            assertThat(counter.recordFailure(NOW.plusSeconds(i), 5, WINDOW, LOCK)).isFalse();
        }
        assertThat(counter.isLocked(NOW.plusSeconds(4))).isFalse();

        assertThat(counter.recordFailure(NOW.plusSeconds(4), 5, WINDOW, LOCK)).isTrue();

        assertThat(counter.isLocked(NOW.plusSeconds(5))).isTrue();
        assertThat(counter.getLockedUntil()).contains(NOW.plusSeconds(4).plus(LOCK));
        assertThat(counter.remainingLock(NOW.plusSeconds(4))).contains(LOCK);
        // Counting starts again from zero after the lock
        assertThat(counter.getFailureCount()).isZero();
    }

    @Test
    void shouldUnlockOnceTheLockDurationHasElapsed() {
        for (int i = 0; i < 5; i++) {
            counter.recordFailure(NOW, 5, WINDOW, LOCK);
        }

        assertThat(counter.isLocked(NOW.plus(LOCK).minusSeconds(1))).isTrue();
        assertThat(counter.isLocked(NOW.plus(LOCK))).isFalse();
    }

    @Test
    void shouldStartANewWindowWhenThePreviousOneHasElapsed() {
        for (int i = 0; i < 4; i++) {
            counter.recordFailure(NOW, 5, WINDOW, LOCK);
        }

        Instant later = NOW.plus(WINDOW);
        assertThat(counter.recordFailure(later, 5, WINDOW, LOCK)).isFalse();

        assertThat(counter.getFailureCount()).isEqualTo(1);
        assertThat(counter.getWindowStartedAt()).contains(later);
        assertThat(counter.isLocked(later)).isFalse();
    }

    @Test
    void shouldIgnoreFailuresWhileLocked() {
        for (int i = 0; i < 5; i++) {
            counter.recordFailure(NOW, 5, WINDOW, LOCK);
        }

        assertThat(counter.recordFailure(NOW.plusSeconds(60), 5, WINDOW, LOCK)).isFalse();

        // The lock is not extended
        assertThat(counter.getLockedUntil()).contains(NOW.plus(LOCK));
        assertThat(counter.getFailureCount()).isZero();
    }

    @Test
    void shouldForgetFailuresAndLiftTheLockOnReset() {
        for (int i = 0; i < 5; i++) {
            counter.recordFailure(NOW, 5, WINDOW, LOCK);
        }
        Instant later = NOW.plusSeconds(30);

        counter.reset(later);

        assertThat(counter.isLocked(later)).isFalse();
        assertThat(counter.getLockedUntil()).isEmpty();
        assertThat(counter.getWindowStartedAt()).isEmpty();
        assertThat(counter.getFailureCount()).isZero();
        assertThat(counter.getUpdatedAt()).isEqualTo(later);
    }

    @Test
    void shouldRejectInvalidState() {
        assertThatIllegalArgumentException().isThrownBy(() -> LoginAttemptCounter.reconstitute(
            LoginAttemptKeyType.IP, "1.2.3.4", -1, NOW, null, NOW));
        assertThatIllegalArgumentException().isThrownBy(() -> LoginAttemptCounter.reconstitute(
            LoginAttemptKeyType.IP, "1.2.3.4", 2, null, null, NOW));
        assertThatIllegalArgumentException().isThrownBy(() -> counter.recordFailure(NOW, 0, WINDOW, LOCK));
    }
}
