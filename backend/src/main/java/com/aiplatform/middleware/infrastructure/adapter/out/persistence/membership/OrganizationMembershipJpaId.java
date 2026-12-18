package com.aiplatform.middleware.infrastructure.adapter.out.persistence.membership;

import java.io.Serializable;
import java.util.UUID;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class OrganizationMembershipJpaId implements Serializable {

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    private static final long serialVersionUID = 1L;

    protected OrganizationMembershipJpaId() {
    }

    public OrganizationMembershipJpaId(
        UUID organizationId,
        UUID userId
    ) {
        this.organizationId = organizationId;
        this.userId = userId;
    }

    public UUID getOrganizationId() {
        return this.organizationId;
    }

    public UUID getUserId() {
        return this.userId;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }

        if (!(obj instanceof OrganizationMembershipJpaId omji)) {
            return false;
        }

        return Objects.equals(omji.getOrganizationId(), getOrganizationId()) &&
            Objects.equals(omji.getUserId(), getUserId());
    }

    @Override 
    public int hashCode() {
        return Objects.hash(getOrganizationId(), getUserId());
    }
}