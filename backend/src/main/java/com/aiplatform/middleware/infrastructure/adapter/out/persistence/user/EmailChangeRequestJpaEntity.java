package com.aiplatform.middleware.infrastructure.adapter.out.persistence.user;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "email_change_requests")
public class EmailChangeRequestJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID userId;

    @Column(nullable = false, updatable = false)
    private String newEmail;

    @Column(nullable = false, updatable = false, length = 64)
    private String tokenHash;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false, updatable = false)
    private Instant expiresAt;

    private Instant usedAt;

    protected EmailChangeRequestJpaEntity() {
    }

    EmailChangeRequestJpaEntity(
        UUID id,
        UUID userId,
        String newEmail,
        String tokenHash,
        Instant createdAt,
        Instant expiresAt,
        Instant usedAt
    ) {
        this.id = id;
        this.userId = userId;
        this.newEmail = newEmail;
        this.tokenHash = tokenHash;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.usedAt = usedAt;
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getNewEmail() { return newEmail; }
    public String getTokenHash() { return tokenHash; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getUsedAt() { return usedAt; }
}
