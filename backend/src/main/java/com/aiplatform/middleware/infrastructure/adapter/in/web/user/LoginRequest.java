package com.aiplatform.middleware.infrastructure.adapter.in.web.user;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Credentials used to log in")
public record LoginRequest(

    @Schema(description = "User email", example = "john.doe@acme.com")
    @NotBlank
    @Email
    String email,

    @Schema(description = "User password", example = "correct-horse-battery", format = "password")
    @NotBlank
    String password

) {}