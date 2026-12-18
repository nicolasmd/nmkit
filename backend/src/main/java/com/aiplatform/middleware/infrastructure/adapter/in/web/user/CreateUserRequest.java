package com.aiplatform.middleware.infrastructure.adapter.in.web.user;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Data required to register a new user")
public record CreateUserRequest(

    @Schema(description = "User email, stored trimmed and lower-cased", example = "john.doe@acme.com")
    @NotBlank
    @Email
    @Size(max = 255)
    String email,

    @Schema(description = "First name", example = "John")
    @NotBlank
    @Size(max = 255)
    String firstName,

    @Schema(description = "Last name", example = "Doe")
    @NotBlank
    @Size(max = 255)
    String lastName,

    @Schema(description = "Password, at least 12 characters", example = "correct-horse-battery", format = "password")
    @NotBlank
    @Size(min = 12)
    String password

) {
}