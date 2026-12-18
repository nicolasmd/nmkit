package com.aiplatform.middleware.application.port.in.admin.organization;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.aiplatform.middleware.application.port.in.organization.OrganizationView;
import com.aiplatform.middleware.application.port.in.organization.invitation.OrganizationInvitationView;
import com.aiplatform.middleware.domain.access.MembershipStatus;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.user.UserStatus;

/**
 * An organization as shown on the platform administration detail page.
 *
 * @param members            every member, active or suspended, oldest first
 * @param pendingInvitations pending invitations, expired or not, newest first
 */
public record OrganizationDetailView(
    OrganizationView organization,
    List<Member> members,
    List<OrganizationInvitationView> pendingInvitations
) {
    public OrganizationDetailView {
        members = List.copyOf(members);
        pendingInvitations = List.copyOf(pendingInvitations);
    }

    /**
     * @param membershipStatus status of the membership in this organization
     * @param userStatus       status of the account on the platform (a member
     *                         can be active here and suspended platform-wide)
     */
    public record Member(
        UUID userId,
        String email,
        String firstName,
        String lastName,
        OrganizationRole role,
        MembershipStatus membershipStatus,
        UserStatus userStatus,
        boolean platformAdmin,
        Instant memberSince
    ) {
    }
}
