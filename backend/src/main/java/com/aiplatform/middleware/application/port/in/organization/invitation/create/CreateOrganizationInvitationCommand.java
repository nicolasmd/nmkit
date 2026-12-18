package com.aiplatform.middleware.application.port.in.organization.invitation.create;

import java.util.Objects;

import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * @param organizationId organization to invite to
 * @param requesterId    user sending the invitation; must be an active ADMIN of the organization
 * @param email          address to invite; it may or may not have an account
 * @param role           role granted when the invitation is accepted
 */
public record CreateOrganizationInvitationCommand(
    OrganizationId organizationId,
    UserId requesterId,
    String email,
    OrganizationRole role
) {
    public CreateOrganizationInvitationCommand {
        Objects.requireNonNull(organizationId);
        Objects.requireNonNull(requesterId);
        Objects.requireNonNull(email);
        Objects.requireNonNull(role);
    }
}
