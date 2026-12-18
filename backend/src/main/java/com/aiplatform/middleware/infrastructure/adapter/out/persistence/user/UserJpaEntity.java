package com.aiplatform.middleware.infrastructure.adapter.out.persistence.user;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class UserJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String firstName;

    @Column(nullable = false)
    private String lastName;

    @Column(nullable = false, length = 50)
    private String status;

    @Column(length = 50)
    private String platformRole;

    private Instant emailVerifiedAt;

    private Instant marketingEmailsUnsubscribedAt;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected UserJpaEntity() {
    }

    protected UserJpaEntity(
        UUID id,
        String email,
        String firstName,
        String lastName,
        String status,
        String platformRole,
        Instant emailVerifiedAt,
        Instant marketingEmailsUnsubscribedAt,
        Instant createdAt,
        Instant updatedAt
    ) {
        this.id = id;
        this.email = email;
        this.firstName = firstName;
        this.lastName = lastName;
        this.status = status;
        this.platformRole = platformRole;
        this.emailVerifiedAt = emailVerifiedAt;
        this.marketingEmailsUnsubscribedAt = marketingEmailsUnsubscribedAt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() {
        return this.id;
    }

    public String getEmail() {
        return this.email;
    }

    public String getFirstName() {
        return this.firstName;
    }

    public String getLastName() {
        return this.lastName;
    }

    public String getStatus() {
        return this.status;
    }

    public String getPlatformRole() {
        return this.platformRole;
    }

    public Instant getEmailVerifiedAt() {
        return this.emailVerifiedAt;
    }

    public Instant getMarketingEmailsUnsubscribedAt() {
        return this.marketingEmailsUnsubscribedAt;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }

    public Instant getUpdatedAt() {
        return this.updatedAt;
    }
}