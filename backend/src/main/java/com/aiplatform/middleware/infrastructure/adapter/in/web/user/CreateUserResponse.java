package com.aiplatform.middleware.infrastructure.adapter.in.web.user;

import java.time.Instant;
import java.util.UUID;

import com.aiplatform.middleware.application.port.in.user.create.CreateUserResult;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Newly created user")
public record CreateUserResponse(
    @Schema(description = "User identifier", example = "3f1c2b7e-8a4d-4e2b-9c1a-5d6e7f8a9b0c")
    UUID id,
    @Schema(description = "Normalized email", example = "john.doe@acme.com")
    String email,
    @Schema(description = "First name", example = "John")
    String firstName,
    @Schema(description = "Last name", example = "Doe")
    String lastName,
    @Schema(description = "Account status", example = "ACTIVE", allowableValues = {"ACTIVE", "INACTIVE"})
    String status,
    @Schema(description = "Creation date (UTC)", example = "2026-01-01T10:00:00Z")
    Instant createdAt
) {
    public static CreateUserResponse from(CreateUserResult result) {
        return new CreateUserResponse(
            result.id(),
            result.email(),
            result.firstName(),
            result.lastName(),
            result.status().name(),
            result.createdAt()
        );
    }
}