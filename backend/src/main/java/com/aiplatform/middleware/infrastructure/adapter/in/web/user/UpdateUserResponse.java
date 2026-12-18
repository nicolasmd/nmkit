package com.aiplatform.middleware.infrastructure.adapter.in.web.user;

import java.time.Instant;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

import com.aiplatform.middleware.application.port.in.user.update.UpdateUserResult;

@Schema(description = "Updated profile of the current user")
public record UpdateUserResponse(
    @Schema(description = "User identifier", example = "3f1c2b7e-8a4d-4e2b-9c1a-5d6e7f8a9b0c")
    UUID id,
    @Schema(description = "User email", example = "john.doe@acme.com")
    String email,
    @Schema(description = "First name", example = "Kelly")
    String firstName,
    @Schema(description = "Last name", example = "Stoire")
    String lastName,
    @Schema(description = "Account status", example = "ACTIVE", allowableValues = {"ACTIVE", "INACTIVE"})
    String status,
    @Schema(description = "Creation date (UTC)", example = "2026-01-01T10:00:00Z")
    Instant createdAt,
    @Schema(description = "Last update date (UTC)", example = "2026-01-02T10:00:00Z")
    Instant updatedAt
) {
    public static UpdateUserResponse from(UpdateUserResult result) {
        return new UpdateUserResponse(
            result.id(),
            result.email(),
            result.firstName(),
            result.lastName(),
            result.status().name(),
            result.createdAt(),
            result.updatedAt()
        );
    }
}
