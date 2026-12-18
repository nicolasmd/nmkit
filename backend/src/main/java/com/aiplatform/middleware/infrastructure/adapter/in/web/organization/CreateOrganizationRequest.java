package com.aiplatform.middleware.infrastructure.adapter.in.web.organization;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Data required to register a new organization")
public record CreateOrganizationRequest(
    @Schema(description = "Organization name", example = "Acme")
    @NotBlank
    @Size(max = 255)
    String name
) {
}