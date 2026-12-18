package com.aiplatform.middleware.application.port.in.organization.invitation.lookup;

import java.time.Instant;

import com.aiplatform.middleware.domain.access.OrganizationRole;

/**
 * What the invited person sees before accepting: who invites them, where,
 * and which account must accept.
 */
public record OrganizationInvitationDetails(
    String organizationName,
    String inviterFirstName,
    String inviterLastName,
    String email,
    OrganizationRole role,
    Instant expiresAt
) {
}
