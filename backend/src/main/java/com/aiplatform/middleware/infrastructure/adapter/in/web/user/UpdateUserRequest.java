package com.aiplatform.middleware.infrastructure.adapter.in.web.user;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "New first and last name of the current user")
public record UpdateUserRequest(

    @Schema(description = "First name", example = "Kelly")
    @NotBlank
    @Size(max = 255)
    String firstName,

    @Schema(description = "Last name", example = "Stoire")
    @NotBlank
    @Size(max = 255)
    String lastName

) {
}
