package com.aiplatform.middleware.application.port.in.admin.user;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.aiplatform.middleware.domain.access.MembershipStatus;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.OrganizationStatus;

/**
 * A user as shown on the platform administration detail page. Returned by
 * every user administration action, so the page refreshes in one call.
 *
 * @param emailVerifiedAt               empty if not verified
 * @param marketingEmailsUnsubscribedAt empty if the user accepts marketing emails
 * @param memberships                   organizations of the user, active or not, oldest first
 */
public record UserDetailView(
    UserSummaryView summary,
    Instant emailVerifiedAt,
    Instant marketingEmailsUnsubscribedAt,
    Instant updatedAt,
    List<Membership> memberships
) {
    public UserDetailView {
        memberships = List.copyOf(memberships);
    }

    /** @param organizationName null if the organization row is missing (should not happen) */
    public record Membership(
        UUID organizationId,
        String organizationName,
        OrganizationStatus organizationStatus,
        OrganizationRole role,
        MembershipStatus status,
        Instant memberSince
    ) {
    }
}
