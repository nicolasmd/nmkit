package com.aiplatform.middleware.application.port.in.organization.getmine;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationStatus;

public record GetMyOrganizationsResult(
    List<Item> organizations
) {
    public record Item(
        UUID id,
        String name,
        OrganizationStatus status,
        OrganizationRole role,
        Instant createdAt
    ) {
        public static Item from(Organization organization, OrganizationMembership membership) {
            return new Item(
                organization.getId().value(),
                organization.getName(),
                organization.getStatus(),
                membership.getRole(),
                organization.getCreatedAt()
            );
        }
    }
}
