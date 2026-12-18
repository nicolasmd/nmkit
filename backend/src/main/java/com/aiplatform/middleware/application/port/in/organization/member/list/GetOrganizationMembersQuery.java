package com.aiplatform.middleware.application.port.in.organization.member.list;

import java.util.Objects;

import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * @param organizationId organization whose members are listed
 * @param requesterId    user asking for it; must be an active member of the organization
 */
public record GetOrganizationMembersQuery(
    OrganizationId organizationId,
    UserId requesterId
) {
    public GetOrganizationMembersQuery {
        Objects.requireNonNull(organizationId);
        Objects.requireNonNull(requesterId);
    }
}
