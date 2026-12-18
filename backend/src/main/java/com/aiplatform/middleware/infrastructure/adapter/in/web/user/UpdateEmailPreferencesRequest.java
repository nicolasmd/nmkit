package com.aiplatform.middleware.infrastructure.adapter.in.web.user;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record UpdateEmailPreferencesRequest(
    @Schema(description = "Receive marketing emails (onboarding sequence). Transactional emails are always sent.", example = "false")
    @NotNull
    Boolean marketingEmails
) {
}
