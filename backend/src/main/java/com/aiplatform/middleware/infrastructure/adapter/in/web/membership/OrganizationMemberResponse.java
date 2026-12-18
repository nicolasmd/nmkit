package com.aiplatform.middleware.infrastructure.adapter.in.web.membership;

import java.time.Instant;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;

@Schema(name = "OrganizationMember", description = "A member of an organization")
public record OrganizationMemberResponse(
    @Schema(description = "Organization identifier", example = "3f1c2b7e-8a4d-4e2b-9c1a-5d6e7f8a9b0c")
    UUID organizationId,
    @Schema(description = "User identifier", example = "8b2d4c6e-1a3f-4b5d-9e7f-0a1b2c3d4e5f")
    UUID userId,
    @Schema(description = "Email address of the user", example = "jane.doe@acme.com")
    String email,
    @Schema(description = "First name of the user", example = "Jane")
    String firstName,
    @Schema(description = "Last name of the user", example = "Doe")
    String lastName,
    @Schema(description = "Member role", example = "MEMBER", allowableValues = {"ADMIN", "MEMBER"})
    String role,
    @Schema(description = "Membership status", example = "ACTIVE", allowableValues = {"ACTIVE", "SUSPENDED"})
    String status,
    @Schema(description = "Date the user joined the organization (UTC)", example = "2026-01-01T10:00:00Z")
    Instant createdAt,
    @Schema(description = "Last modification date of the membership (UTC)", example = "2026-01-01T10:00:00Z")
    Instant updatedAt
) {
    public static OrganizationMemberResponse from(OrganizationMemberView view) {
        return new OrganizationMemberResponse(
            view.organizationId(),
            view.userId(),
            view.email(),
            view.firstName(),
            view.lastName(),
            view.role().name(),
            view.status().name(),
            view.createdAt(),
            view.updatedAt()
        );
    }
}
