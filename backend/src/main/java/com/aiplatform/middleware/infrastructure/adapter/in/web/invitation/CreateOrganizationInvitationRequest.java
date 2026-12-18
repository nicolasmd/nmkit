package com.aiplatform.middleware.infrastructure.adapter.in.web.invitation;

import com.aiplatform.middleware.domain.access.OrganizationRole;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Email address to invite and role granted on acceptance")
public record CreateOrganizationInvitationRequest(
    @Schema(description = "Email address to invite; it may or may not have an account", example = "jane.doe@acme.com")
    @NotBlank
    @Size(max = 255)
    // Same rule as the domain Email, so an accepted value never fails later
    @Email(regexp = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+$")
    String email,
    @Schema(description = "Role granted when the invitation is accepted", example = "MEMBER")
    @NotNull
    OrganizationRole role
) {
}
