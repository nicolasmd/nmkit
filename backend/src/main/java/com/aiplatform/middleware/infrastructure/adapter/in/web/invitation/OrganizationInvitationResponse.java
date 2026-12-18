package com.aiplatform.middleware.infrastructure.adapter.in.web.invitation;

import java.time.Instant;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

import com.aiplatform.middleware.application.port.in.organization.invitation.OrganizationInvitationView;

@Schema(name = "OrganizationInvitation", description = "A pending invitation to join an organization")
public record OrganizationInvitationResponse(
    @Schema(description = "Invitation identifier", example = "5a7c9e1b-2d4f-4a6b-8c0d-1e2f3a4b5c6d")
    UUID id,
    @Schema(description = "Organization identifier", example = "3f1c2b7e-8a4d-4e2b-9c1a-5d6e7f8a9b0c")
    UUID organizationId,
    @Schema(description = "Invited email address (lower case)", example = "jane.doe@acme.com")
    String email,
    @Schema(description = "Role granted on acceptance", example = "MEMBER", allowableValues = {"ADMIN", "MEMBER"})
    String role,
    @Schema(description = "User who sent the invitation", example = "8b2d4c6e-1a3f-4b5d-9e7f-0a1b2c3d4e5f")
    UUID invitedBy,
    @Schema(description = "Sending date (UTC)", example = "2026-01-01T10:00:00Z")
    Instant createdAt,
    @Schema(description = "Expiry date of the link (UTC)", example = "2026-01-08T10:00:00Z")
    Instant expiresAt,
    @Schema(description = "Whether the link has expired; invite the address again to send a new one", example = "false")
    boolean expired
) {
    public static OrganizationInvitationResponse from(OrganizationInvitationView view) {
        return new OrganizationInvitationResponse(
            view.id(),
            view.organizationId(),
            view.email(),
            view.role().name(),
            view.invitedBy(),
            view.createdAt(),
            view.expiresAt(),
            view.expired()
        );
    }
}
