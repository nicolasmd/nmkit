package com.aiplatform.middleware.application.port.in.organization.member.changerole;

import java.util.Objects;

import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * @param organizationId organization of the member
 * @param requesterId    user asking for it; must be an active ADMIN of the organization
 * @param userId         member whose role changes (may be the requester)
 * @param role           new role
 */
public record ChangeOrganizationMemberRoleCommand(
    OrganizationId organizationId,
    UserId requesterId,
    UserId userId,
    OrganizationRole role
) {
    public ChangeOrganizationMemberRoleCommand {
        Objects.requireNonNull(organizationId);
        Objects.requireNonNull(requesterId);
        Objects.requireNonNull(userId);
        Objects.requireNonNull(role);
    }
}
