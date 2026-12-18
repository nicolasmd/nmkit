package com.aiplatform.middleware.application.port.in.organization.member.add;

import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * @param organizationId organization to add the member to
 * @param requesterId    user asking for it; must be an active ADMIN of the organization
 * @param userId         user to add as a member
 * @param role           role granted to the new member
 */
public record AddOrganizationMemberCommand(
    OrganizationId organizationId,
    UserId requesterId,
    UserId userId,
    OrganizationRole role
) {
}
