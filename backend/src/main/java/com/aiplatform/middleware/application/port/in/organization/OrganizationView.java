package com.aiplatform.middleware.application.port.in.organization;

import java.time.Instant;
import java.util.UUID;

import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationStatus;

/**
 * State of an organization as returned by the use cases (create, get, update,
 * activate, deactivate). Shared on purpose: they all return "the organization",
 * so a new field is added in one place. A use case returning a different shape
 * gets its own Result instead.
 */
public record OrganizationView(
    UUID id,
    String name,
    OrganizationStatus status,
    Instant createdAt,
    Instant updatedAt
) {
    public static OrganizationView from(Organization organization) {
        return new OrganizationView(
            organization.getId().value(),
            organization.getName(),
            organization.getStatus(),
            organization.getCreatedAt(),
            organization.getUpdatedAt()
        );
    }
}
