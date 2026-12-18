package com.aiplatform.middleware.infrastructure.adapter.out.persistence.membership;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "organization_memberships")
public class OrganizationMembershipJpaEntity {

    @EmbeddedId
    private OrganizationMembershipJpaId id;

    @Column(nullable = false)
    private String role;

    @Column(nullable = false)
    private String status;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected OrganizationMembershipJpaEntity() {
    }

    public OrganizationMembershipJpaEntity(
        OrganizationMembershipJpaId id,
        String role,
        String status,
        Instant createdAt,
        Instant updatedAt
    ) {
        this.id = id;
        this.role = role;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public OrganizationMembershipJpaId getId() {
        return this.id;
    }

    public String getRole() {
        return this.role;
    }

    public String getStatus() {
        return this.status;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }

    public Instant getUpdatedAt() {
        return this.updatedAt;
    }
}