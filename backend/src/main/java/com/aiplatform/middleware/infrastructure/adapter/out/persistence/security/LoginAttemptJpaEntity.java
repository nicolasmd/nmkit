package com.aiplatform.middleware.infrastructure.adapter.out.persistence.security;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "login_attempts")
public class LoginAttemptJpaEntity {

    @EmbeddedId
    private LoginAttemptJpaId id;

    @Column(nullable = false)
    private int failureCount;

    private Instant windowStartedAt;

    private Instant lockedUntil;

    @Column(nullable = false)
    private Instant updatedAt;

    protected LoginAttemptJpaEntity() {
    }

    LoginAttemptJpaEntity(
        LoginAttemptJpaId id,
        int failureCount,
        Instant windowStartedAt,
        Instant lockedUntil,
        Instant updatedAt
    ) {
        this.id = id;
        this.failureCount = failureCount;
        this.windowStartedAt = windowStartedAt;
        this.lockedUntil = lockedUntil;
        this.updatedAt = updatedAt;
    }

    public LoginAttemptJpaId getId() { return id; }
    public int getFailureCount() { return failureCount; }
    public Instant getWindowStartedAt() { return windowStartedAt; }
    public Instant getLockedUntil() { return lockedUntil; }
    public Instant getUpdatedAt() { return updatedAt; }
}
