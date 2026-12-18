package com.aiplatform.middleware.application.service.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.aiplatform.middleware.application.port.in.user.TooManyLoginAttemptsException;
import com.aiplatform.middleware.application.port.out.security.LoginAttemptRepository;
import com.aiplatform.middleware.domain.security.LoginAttemptCounter;
import com.aiplatform.middleware.domain.security.LoginAttemptKeyType;
import com.aiplatform.middleware.support.RecordingAuditLog;
import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.audit.AuditTargetType;

class LoginThrottleServiceTest {

    private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");
    private static final String EMAIL = "jane@acme.com";
    private static final String IP = "203.0.113.7";

    private final InMemoryLoginAttemptRepository repository = new InMemoryLoginAttemptRepository();
    private LoginThrottleService service;
    private final RecordingAuditLog auditLog = new RecordingAuditLog();

    @BeforeEach
    void setUp() {
        service = new LoginThrottleService(
            repository,
            Clock.fixed(NOW, ZoneOffset.UTC),
            new LoginThrottleSettings(3, 5, Duration.ofMinutes(15), Duration.ofMinutes(10)),
            auditLog
        );
    }

    @Test
    void shouldAllowUntilTheAccountLimitIsReached() {
        service.recordFailure(EMAIL, IP);
        service.recordFailure(EMAIL, IP);
        assertThatNoException().isThrownBy(() -> service.ensureAllowed(EMAIL, IP));

        service.recordFailure(EMAIL, IP);

        assertThatThrownBy(() -> service.ensureAllowed(EMAIL, "198.51.100.1"))
            .isInstanceOfSatisfying(TooManyLoginAttemptsException.class,
                exception -> assertThat(exception.getRetryAfter()).isEqualTo(Duration.ofMinutes(10)));
        // Another email from the same IP is still allowed (IP limit not reached)
        assertThatNoException().isThrownBy(() -> service.ensureAllowed("other@acme.com", IP));
    }

    @Test
    void shouldRecordOneAuditEventPerLockNotPerRefusedAttempt() {
        service.recordFailure(" Jane@Acme.com", IP);
        service.recordFailure(EMAIL, IP);
        assertThat(auditLog.events()).isEmpty();

        service.recordFailure(EMAIL, IP);
        service.recordFailure(EMAIL, IP); // during the lock: not a new lock

        assertThat(auditLog.single().action()).isEqualTo(AuditAction.LOGIN_LOCKED);
        assertThat(auditLog.single().actorId()).isEmpty();
        assertThat(auditLog.single().targetId()).isEqualTo(EMAIL);
        assertThat(auditLog.single().details())
            .containsEntry("keyType", "ACCOUNT")
            .containsEntry("lockSeconds", "600");
    }

    @Test
    void shouldNormalizeTheEmailKey() {
        for (int i = 0; i < 3; i++) {
            service.recordFailure("  Jane@ACME.com ", IP);
        }

        assertThatThrownBy(() -> service.ensureAllowed(EMAIL, "198.51.100.1"))
            .isInstanceOf(TooManyLoginAttemptsException.class);
    }

    @Test
    void shouldLockTheIpAcrossEmails() {
        for (int i = 0; i < 5; i++) {
            service.recordFailure("user" + i + "@acme.com", IP);
        }

        assertThatThrownBy(() -> service.ensureAllowed("fresh@acme.com", IP))
            .isInstanceOf(TooManyLoginAttemptsException.class);
        assertThatNoException().isThrownBy(() -> service.ensureAllowed("fresh@acme.com", "198.51.100.1"));
        assertThat(auditLog.single().action()).isEqualTo(AuditAction.LOGIN_LOCKED);
        assertThat(auditLog.single().targetType()).isEqualTo(AuditTargetType.LOGIN);
        assertThat(auditLog.single().targetId()).isEqualTo(IP);
        assertThat(auditLog.single().details()).containsEntry("keyType", "IP");
    }

    @Test
    void shouldClearOnlyTheAccountCounterOnSuccess() {
        service.recordFailure(EMAIL, IP);
        service.recordFailure(EMAIL, IP);

        service.recordSuccess(EMAIL);

        assertThat(repository.find(LoginAttemptKeyType.ACCOUNT, EMAIL).orElseThrow().getFailureCount()).isZero();
        assertThat(repository.find(LoginAttemptKeyType.IP, IP).orElseThrow().getFailureCount()).isEqualTo(2);
    }

    @Test
    void shouldLiftTheAccountLockOnReset() {
        for (int i = 0; i < 3; i++) {
            service.recordFailure(EMAIL, IP);
        }

        service.reset(EMAIL);

        assertThatNoException().isThrownBy(() -> service.ensureAllowed(EMAIL, "198.51.100.1"));
    }

    @Test
    void shouldNotWriteAnythingOnSuccessWithoutFailures() {
        service.recordSuccess(EMAIL);

        assertThat(repository.writes).isZero();
    }

    @Test
    void shouldUseAPlaceholderForAMissingIp() {
        assertThat(LoginThrottleService.ipKey(null)).isEqualTo("unknown");
        assertThat(LoginThrottleService.ipKey(" ")).isEqualTo("unknown");
        assertThat(LoginThrottleService.accountKey("x".repeat(300))).hasSize(255);
    }

    /** Stores copies, like a database: changes count only once saved. */
    private static final class InMemoryLoginAttemptRepository implements LoginAttemptRepository {

        private final Map<String, LoginAttemptCounter> rows = new HashMap<>();
        private int writes;

        @Override
        public Optional<LoginAttemptCounter> find(LoginAttemptKeyType keyType, String key) {
            return Optional.ofNullable(rows.get(keyType + ":" + key)).map(InMemoryLoginAttemptRepository::copy);
        }

        @Override
        public LoginAttemptCounter lockOrCreate(LoginAttemptKeyType keyType, String key, Instant now) {
            return find(keyType, key).orElseGet(() -> LoginAttemptCounter.start(keyType, key, now));
        }

        @Override
        public void save(LoginAttemptCounter counter) {
            writes++;
            rows.put(counter.getKeyType() + ":" + counter.getKey(), copy(counter));
        }

        private static LoginAttemptCounter copy(LoginAttemptCounter counter) {
            return LoginAttemptCounter.reconstitute(
                counter.getKeyType(),
                counter.getKey(),
                counter.getFailureCount(),
                counter.getWindowStartedAt().orElse(null),
                counter.getLockedUntil().orElse(null),
                counter.getUpdatedAt()
            );
        }
    }
}
