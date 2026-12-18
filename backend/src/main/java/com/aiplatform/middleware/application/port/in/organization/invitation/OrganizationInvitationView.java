package com.aiplatform.middleware.application.port.in.organization.invitation;

import java.time.Instant;
import java.util.UUID;

import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.invitation.OrganizationInvitation;

/**
 * A pending invitation, as shown to the administrators of the organization.
 *
 * @param expired whether the invitation can no longer be accepted; an
 *                administrator can invite the same email again
 */
public record OrganizationInvitationView(
    UUID id,
    UUID organizationId,
    String email,
    OrganizationRole role,
    UUID invitedBy,
    Instant createdAt,
    Instant expiresAt,
    boolean expired
) {
    public static OrganizationInvitationView from(OrganizationInvitation invitation, Instant now) {
        return new OrganizationInvitationView(
            invitation.getId().value(),
            invitation.getOrganizationId().value(),
            invitation.getEmail().value(),
            invitation.getRole(),
            invitation.getInvitedBy().value(),
            invitation.getCreatedAt(),
            invitation.getExpiresAt(),
            invitation.isExpired(now)
        );
    }
}
