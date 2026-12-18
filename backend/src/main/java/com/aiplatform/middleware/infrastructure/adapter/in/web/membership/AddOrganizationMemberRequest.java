package com.aiplatform.middleware.infrastructure.adapter.in.web.membership;

import java.util.UUID;

import com.aiplatform.middleware.domain.access.OrganizationRole;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Data required to add an existing user to an organization")
public record AddOrganizationMemberRequest(
    @Schema(description = "Identifier of the user to add", example = "3f1c2b7e-8a4d-4e2b-9c1a-5d6e7f8a9b0c")
    @NotNull
    UUID userId,
    @Schema(description = "Role granted to the user in the organization", example = "MEMBER")
    @NotNull
    OrganizationRole role
) {
}
