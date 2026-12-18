package com.aiplatform.middleware.infrastructure.adapter.out.persistence.invitation;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "organization_invitations")
public class OrganizationInvitationJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID organizationId;

    @Column(nullable = false, updatable = false)
    private String email;

    @Column(nullable = false, updatable = false)
    private String role;

    @Column(nullable = false, updatable = false, length = 64)
    private String tokenHash;

    @Column(nullable = false, updatable = false)
    private UUID invitedBy;

    @Column(nullable = false)
    private String status;

    private UUID acceptedBy;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false, updatable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected OrganizationInvitationJpaEntity() {
    }

    OrganizationInvitationJpaEntity(
        UUID id,
        UUID organizationId,
        String email,
        String role,
        String tokenHash,
        UUID invitedBy,
        String status,
        UUID acceptedBy,
        Instant createdAt,
        Instant expiresAt,
        Instant updatedAt
    ) {
        this.id = id;
        this.organizationId = organizationId;
        this.email = email;
        this.role = role;
        this.tokenHash = tokenHash;
        this.invitedBy = invitedBy;
        this.status = status;
        this.acceptedBy = acceptedBy;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public String getEmail() { return email; }
    public String getRole() { return role; }
    public String getTokenHash() { return tokenHash; }
    public UUID getInvitedBy() { return invitedBy; }
    public String getStatus() { return status; }
    public UUID getAcceptedBy() { return acceptedBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
