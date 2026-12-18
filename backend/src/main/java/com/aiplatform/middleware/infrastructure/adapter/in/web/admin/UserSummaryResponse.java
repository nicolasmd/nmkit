package com.aiplatform.middleware.infrastructure.adapter.in.web.admin;

import java.time.Instant;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

import com.aiplatform.middleware.application.port.in.admin.user.UserSummaryView;
import com.aiplatform.middleware.domain.user.UserStatus;

@Schema(name = "AdminUserSummary", description = "A user in the platform administration list")
public record UserSummaryResponse(
    @Schema(description = "User identifier", example = "0b8f0e8a-3c3e-4b8e-9d2f-1c2b3a4d5e6f")
    UUID id,
    @Schema(description = "Email address", example = "jane.doe@acme.com")
    String email,
    @Schema(example = "Jane")
    String firstName,
    @Schema(example = "Doe")
    String lastName,
    @Schema(description = "ACTIVE, SUSPENDED (by a platform administrator) or INACTIVE (closed)", example = "ACTIVE")
    UserStatus status,
    @Schema(description = "Whether the user is a platform administrator", example = "false")
    boolean platformAdmin,
    @Schema(description = "Whether the user verified their email address", example = "true")
    boolean emailVerified,
    @Schema(description = "Signup date", example = "2026-03-10T08:00:00Z")
    Instant createdAt
) {
    public static UserSummaryResponse from(UserSummaryView view) {
        return new UserSummaryResponse(
            view.id(), view.email(), view.firstName(), view.lastName(),
            view.status(), view.platformAdmin(), view.emailVerified(), view.createdAt());
    }
}
