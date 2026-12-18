package com.aiplatform.middleware.infrastructure.adapter.in.web.admin;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

import com.aiplatform.middleware.application.port.in.admin.organization.OrganizationDetailView;
import com.aiplatform.middleware.domain.access.MembershipStatus;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.user.UserStatus;
import com.aiplatform.middleware.infrastructure.adapter.in.web.invitation.OrganizationInvitationResponse;
import com.aiplatform.middleware.infrastructure.adapter.in.web.organization.OrganizationResponse;

@Schema(name = "AdminOrganizationDetail", description = "An organization, its members and pending invitations, as seen by a platform administrator")
public record OrganizationDetailResponse(
    @Schema(description = "The organization")
    OrganizationResponse organization,
    @Schema(description = "Every member, active or suspended, oldest first")
    List<Member> members,
    @Schema(description = "Pending invitations, expired or not, newest first")
    List<OrganizationInvitationResponse> pendingInvitations
) {
    @Schema(name = "AdminOrganizationMember")
    public record Member(
        @Schema(example = "8b2d4c6e-1a3f-4b5d-9e7f-0a1b2c3d4e5f")
        UUID userId,
        @Schema(example = "jane.doe@acme.com")
        String email,
        @Schema(example = "Jane")
        String firstName,
        @Schema(example = "Doe")
        String lastName,
        @Schema(description = "Role in the organization", example = "ADMIN")
        OrganizationRole role,
        @Schema(description = "Status of the membership in the organization", example = "ACTIVE")
        MembershipStatus membershipStatus,
        @Schema(description = "Status of the account on the platform", example = "ACTIVE")
        UserStatus userStatus,
        @Schema(description = "Whether the user is a platform administrator", example = "false")
        boolean platformAdmin,
        @Schema(example = "2026-03-10T08:10:00Z")
        Instant memberSince
    ) {
    }

    public static OrganizationDetailResponse from(OrganizationDetailView view) {
        return new OrganizationDetailResponse(
            OrganizationResponse.from(view.organization()),
            view.members().stream()
                .map(m -> new Member(
                    m.userId(), m.email(), m.firstName(), m.lastName(), m.role(),
                    m.membershipStatus(), m.userStatus(), m.platformAdmin(), m.memberSince()))
                .toList(),
            view.pendingInvitations().stream().map(OrganizationInvitationResponse::from).toList());
    }
}
