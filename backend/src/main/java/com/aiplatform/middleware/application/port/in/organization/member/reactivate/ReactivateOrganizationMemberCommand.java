package com.aiplatform.middleware.application.port.in.organization.member.reactivate;

import java.util.Objects;

import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * @param organizationId organization of the member
 * @param requesterId    user asking for it; must be an active ADMIN of the organization
 * @param userId         member to reactivate
 */
public record ReactivateOrganizationMemberCommand(
    OrganizationId organizationId,
    UserId requesterId,
    UserId userId
) {
    public ReactivateOrganizationMemberCommand {
        Objects.requireNonNull(organizationId);
        Objects.requireNonNull(requesterId);
        Objects.requireNonNull(userId);
    }
}
