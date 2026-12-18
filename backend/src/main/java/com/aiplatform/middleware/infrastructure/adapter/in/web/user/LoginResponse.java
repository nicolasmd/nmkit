package com.aiplatform.middleware.infrastructure.adapter.in.web.user;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Authenticated user")
public record LoginResponse(
    @Schema(description = "Email of the authenticated user", example = "john.doe@acme.com")
    String email
) {}