package com.aiplatform.middleware.application.port.in.organization.invitation.revoke;

import java.util.Objects;

import com.aiplatform.middleware.domain.invitation.OrganizationInvitationId;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * @param organizationId organization of the invitation
 * @param requesterId    user asking for it; must be an active ADMIN of the organization
 * @param invitationId   invitation to revoke
 */
public record RevokeOrganizationInvitationCommand(
    OrganizationId organizationId,
    UserId requesterId,
    OrganizationInvitationId invitationId
) {
    public RevokeOrganizationInvitationCommand {
        Objects.requireNonNull(organizationId);
        Objects.requireNonNull(requesterId);
        Objects.requireNonNull(invitationId);
    }
}
