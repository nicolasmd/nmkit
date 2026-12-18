package com.aiplatform.middleware.application.port.in.organization.member.get;

import java.util.Objects;

import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * @param organizationId organization of the member
 * @param requesterId    user asking for it; must be an active member of the organization
 * @param userId         member to read
 */
public record GetOrganizationMemberQuery(
    OrganizationId organizationId,
    UserId requesterId,
    UserId userId
) {
    public GetOrganizationMemberQuery {
        Objects.requireNonNull(organizationId);
        Objects.requireNonNull(requesterId);
        Objects.requireNonNull(userId);
    }
}
