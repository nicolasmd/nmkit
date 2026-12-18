package com.aiplatform.middleware.domain.invitation;

/**
 * Stored status of an invitation. "Expired" is not a status: a PENDING
 * invitation past its expiry date is expired, see
 * {@link OrganizationInvitation#isExpired}.
 */
public enum InvitationStatus {
    PENDING,
    ACCEPTED,
    REVOKED
}
