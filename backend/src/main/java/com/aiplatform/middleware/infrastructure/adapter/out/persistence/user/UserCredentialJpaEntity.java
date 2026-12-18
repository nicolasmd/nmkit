package com.aiplatform.middleware.infrastructure.adapter.out.persistence.user;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "user_credentials")
public class UserCredentialJpaEntity {

    @Id
    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    protected UserCredentialJpaEntity() {
    }

    protected UserCredentialJpaEntity(
        UUID userId,
        String passwordHash
    ) {
        this.userId = userId;
        this.passwordHash = passwordHash;
    }

    public UUID getUserId() {
        return this.userId;
    }

    public String getPasswordHash() {
        return this.passwordHash;
    }
}
