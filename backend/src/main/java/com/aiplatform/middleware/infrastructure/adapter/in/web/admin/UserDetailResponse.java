package com.aiplatform.middleware.infrastructure.adapter.in.web.admin;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

import com.aiplatform.middleware.application.port.in.admin.user.UserDetailView;
import com.aiplatform.middleware.domain.access.MembershipStatus;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.OrganizationStatus;

@Schema(name = "AdminUserDetail", description = "A user and their organizations, as seen by a platform administrator")
public record UserDetailResponse(
    @Schema(description = "Identity and status")
    UserSummaryResponse user,
    @Schema(description = "When the email was verified; null if not verified", example = "2026-03-10T08:05:00Z")
    Instant emailVerifiedAt,
    @Schema(description = "When the user opted out of marketing emails; null if they accept them")
    Instant marketingEmailsUnsubscribedAt,
    @Schema(description = "Last change of the account", example = "2026-03-12T10:00:00Z")
    Instant updatedAt,
    @Schema(description = "Organizations of the user, active or not, oldest first")
    List<Membership> memberships
) {
    @Schema(name = "AdminUserMembership")
    public record Membership(
        @Schema(example = "3f1c2b7e-8a4d-4e2b-9c1a-5d6e7f8a9b0c")
        UUID organizationId,
        @Schema(example = "Acme")
        String organizationName,
        @Schema(example = "ACTIVE")
        OrganizationStatus organizationStatus,
        @Schema(description = "Role of the user in the organization", example = "ADMIN")
        OrganizationRole role,
        @Schema(description = "Status of the membership", example = "ACTIVE")
        MembershipStatus status,
        @Schema(example = "2026-03-10T08:10:00Z")
        Instant memberSince
    ) {
    }

    public static UserDetailResponse from(UserDetailView view) {
        return new UserDetailResponse(
            UserSummaryResponse.from(view.summary()),
            view.emailVerifiedAt(),
            view.marketingEmailsUnsubscribedAt(),
            view.updatedAt(),
            view.memberships().stream()
                .map(m -> new Membership(
                    m.organizationId(), m.organizationName(), m.organizationStatus(),
                    m.role(), m.status(), m.memberSince()))
                .toList());
    }
}
