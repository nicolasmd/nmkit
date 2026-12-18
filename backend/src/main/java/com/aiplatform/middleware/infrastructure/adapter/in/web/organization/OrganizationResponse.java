package com.aiplatform.middleware.infrastructure.adapter.in.web.organization;

import java.time.Instant;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

import com.aiplatform.middleware.application.port.in.organization.OrganizationView;

/**
 * Organization returned by every endpoint that answers with "the organization"
 * (create, get, update, activate, deactivate): one OpenAPI schema, reused.
 */
@Schema(name = "Organization", description = "Organization details")
public record OrganizationResponse(
    @Schema(description = "Organization identifier", example = "3f1c2b7e-8a4d-4e2b-9c1a-5d6e7f8a9b0c")
    UUID id,
    @Schema(description = "Organization name", example = "Acme")
    String name,
    @Schema(description = "Organization status", example = "ACTIVE", allowableValues = {"ACTIVE", "INACTIVE", "SUSPENDED"})
    String status,
    @Schema(description = "Creation date (UTC)", example = "2026-01-01T10:00:00Z")
    Instant createdAt,
    @Schema(description = "Last modification date (UTC)", example = "2026-01-02T15:30:00Z")
    Instant updatedAt
) {
    public static OrganizationResponse from(OrganizationView view) {
        return new OrganizationResponse(
            view.id(),
            view.name(),
            view.status().name(),
            view.createdAt(),
            view.updatedAt()
        );
    }
}
