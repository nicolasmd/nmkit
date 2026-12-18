package com.aiplatform.middleware.infrastructure.adapter.in.web.user;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Email address of the account whose password was forgotten")
public record ForgotPasswordRequest(

    // No format check: an invalid address is treated like an unknown one (same 202)
    @Schema(description = "Email address of the account", example = "jane.doe@acme.com")
    @NotBlank
    @Size(max = 255)
    String email

) {
}
