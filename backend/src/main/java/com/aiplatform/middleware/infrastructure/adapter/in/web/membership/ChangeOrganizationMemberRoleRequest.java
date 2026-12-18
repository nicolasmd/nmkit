package com.aiplatform.middleware.infrastructure.adapter.in.web.membership;

import com.aiplatform.middleware.domain.access.OrganizationRole;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "New role of an organization member")
public record ChangeOrganizationMemberRoleRequest(
    @Schema(description = "New role", example = "ADMIN")
    @NotNull
    OrganizationRole role
) {
}
