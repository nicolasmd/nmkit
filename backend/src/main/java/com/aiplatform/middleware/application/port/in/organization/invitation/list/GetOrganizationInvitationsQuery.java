package com.aiplatform.middleware.application.port.in.organization.invitation.list;

import java.util.Objects;

import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * @param organizationId organization whose pending invitations are listed
 * @param requesterId    user asking for it; must be an active ADMIN of the organization
 */
public record GetOrganizationInvitationsQuery(
    OrganizationId organizationId,
    UserId requesterId
) {
    public GetOrganizationInvitationsQuery {
        Objects.requireNonNull(organizationId);
        Objects.requireNonNull(requesterId);
    }
}
