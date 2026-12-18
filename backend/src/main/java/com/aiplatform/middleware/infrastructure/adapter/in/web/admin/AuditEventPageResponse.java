package com.aiplatform.middleware.infrastructure.adapter.in.web.admin;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

import com.aiplatform.middleware.application.port.in.admin.audit.list.ListAuditEventsResult;

@Schema(name = "AuditEventPage", description = "One page of audit events, newest first")
public record AuditEventPageResponse(
    @Schema(description = "Events of the page")
    List<AuditEventResponse> items,
    @Schema(description = "Zero-based page index", example = "0")
    int page,
    @Schema(description = "Requested page size", example = "50")
    int size,
    @Schema(description = "Number of events matching the filters", example = "420")
    long totalElements,
    @Schema(description = "Number of pages", example = "9")
    int totalPages
) {
    public static AuditEventPageResponse from(ListAuditEventsResult result) {
        return new AuditEventPageResponse(
            result.items().stream().map(AuditEventResponse::from).toList(),
            result.page(), result.size(), result.totalElements(), result.totalPages());
    }
}
