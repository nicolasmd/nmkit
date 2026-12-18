package com.aiplatform.middleware.infrastructure.adapter.in.web.organization;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Full set of editable organization information (PUT: every field must be sent)")
public record UpdateOrganizationRequest(
    // required and maxLength are inferred by springdoc from @NotBlank / @Size
    @Schema(description = "New organization name; leading and trailing spaces are removed", example = "Acme Corporation")
    @NotBlank
    @Size(max = 255)
    String name
) {
}
