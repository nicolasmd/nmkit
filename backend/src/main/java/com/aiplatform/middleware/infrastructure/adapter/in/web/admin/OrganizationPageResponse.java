package com.aiplatform.middleware.infrastructure.adapter.in.web.admin;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

import com.aiplatform.middleware.application.port.in.admin.organization.list.ListOrganizationsResult;
import com.aiplatform.middleware.infrastructure.adapter.in.web.organization.OrganizationResponse;

@Schema(name = "OrganizationPage", description = "One page of organizations, newest first")
public record OrganizationPageResponse(
    @Schema(description = "Organizations of the page")
    List<OrganizationResponse> items,
    @Schema(description = "Zero-based page index", example = "0")
    int page,
    @Schema(description = "Requested page size", example = "20")
    int size,
    @Schema(description = "Number of organizations on the platform", example = "42")
    long totalElements,
    @Schema(description = "Number of pages", example = "3")
    int totalPages
) {
    public static OrganizationPageResponse from(ListOrganizationsResult result) {
        return new OrganizationPageResponse(
            result.items().stream().map(OrganizationResponse::from).toList(),
            result.page(),
            result.size(),
            result.totalElements(),
            result.totalPages()
        );
    }
}
