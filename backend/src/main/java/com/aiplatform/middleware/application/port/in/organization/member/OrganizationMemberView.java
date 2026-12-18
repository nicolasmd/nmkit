package com.aiplatform.middleware.application.port.in.organization.member;

import java.time.Instant;
import java.util.UUID;

import com.aiplatform.middleware.domain.access.MembershipStatus;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.user.User;

/**
 * A member of an organization as returned by the member use cases:
 * the membership itself plus the identity of the user.
 */
public record OrganizationMemberView(
    UUID organizationId,
    UUID userId,
    String email,
    String firstName,
    String lastName,
    OrganizationRole role,
    MembershipStatus status,
    Instant createdAt,
    Instant updatedAt
) {
    /**
     * @throws IllegalArgumentException if the user is not the one of the membership
     */
    public static OrganizationMemberView from(OrganizationMembership membership, User user) {
        if (!membership.getUserId().equals(user.getId())) {
            throw new IllegalArgumentException("User does not match the membership");
        }

        return new OrganizationMemberView(
            membership.getOrganizationId().value(),
            membership.getUserId().value(),
            user.getEmail().value(),
            user.getFirstName(),
            user.getLastName(),
            membership.getRole(),
            membership.getStatus(),
            membership.getCreatedAt(),
            membership.getUpdatedAt()
        );
    }
}
