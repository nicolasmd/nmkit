package com.aiplatform.middleware.infrastructure.adapter.in.web.invitation;

import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;

import com.aiplatform.middleware.application.port.in.organization.invitation.lookup.OrganizationInvitationDetails;

@Schema(name = "OrganizationInvitationDetails", description = "An invitation as shown to the invited person")
public record OrganizationInvitationDetailsResponse(
    @Schema(description = "Name of the organization", example = "Acme")
    String organizationName,
    @Schema(description = "First name of the person who sent the invitation", example = "John")
    String inviterFirstName,
    @Schema(description = "Last name of the person who sent the invitation", example = "Smith")
    String inviterLastName,
    @Schema(description = "Invited email address: the account accepting must have it", example = "jane.doe@acme.com")
    String email,
    @Schema(description = "Role granted on acceptance", example = "MEMBER", allowableValues = {"ADMIN", "MEMBER"})
    String role,
    @Schema(description = "Expiry date of the link (UTC)", example = "2026-01-08T10:00:00Z")
    Instant expiresAt
) {
    public static OrganizationInvitationDetailsResponse from(OrganizationInvitationDetails details) {
        return new OrganizationInvitationDetailsResponse(
            details.organizationName(),
            details.inviterFirstName(),
            details.inviterLastName(),
            details.email(),
            details.role().name(),
            details.expiresAt()
        );
    }
}
