package com.aiplatform.middleware.infrastructure.adapter.in.web.organization;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

import com.aiplatform.middleware.application.port.in.organization.getmine.GetMyOrganizationsResult;

@Schema(description = "Organizations the current user is an active member of")
public record GetMyOrganizationsResponse(
    @Schema(description = "Organizations of the current user")
    List<Item> organizations
) {

    @Schema(name = "MyOrganization", description = "An organization of the current user")
    public record Item(
        @Schema(description = "Organization identifier", example = "3f1c2b7e-8a4d-4e2b-9c1a-5d6e7f8a9b0c")
        UUID id,
        @Schema(description = "Organization name", example = "Acme")
        String name,
        @Schema(description = "Organization status", example = "ACTIVE", allowableValues = {"ACTIVE", "INACTIVE", "SUSPENDED"})
        String status,
        @Schema(description = "Role of the current user in this organization", example = "ADMIN", allowableValues = {"ADMIN", "MEMBER"})
        String role,
        @Schema(description = "Creation date (UTC)", example = "2026-01-01T10:00:00Z")
        Instant createdAt
    ) {
        static Item from(GetMyOrganizationsResult.Item item) {
            return new Item(
                item.id(),
                item.name(),
                item.status().name(),
                item.role().name(),
                item.createdAt()
            );
        }
    }

    public static GetMyOrganizationsResponse from(GetMyOrganizationsResult result) {
        return new GetMyOrganizationsResponse(
            result.organizations().stream()
                .map(Item::from)
                .toList()
        );
    }
}
