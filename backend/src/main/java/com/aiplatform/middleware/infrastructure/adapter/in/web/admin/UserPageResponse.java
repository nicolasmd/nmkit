package com.aiplatform.middleware.infrastructure.adapter.in.web.admin;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

import com.aiplatform.middleware.application.port.in.admin.user.list.ListUsersResult;

@Schema(name = "AdminUserPage", description = "One page of users, newest first")
public record UserPageResponse(
    @Schema(description = "Users of the page")
    List<UserSummaryResponse> items,
    @Schema(description = "Zero-based page index", example = "0")
    int page,
    @Schema(description = "Requested page size", example = "20")
    int size,
    @Schema(description = "Number of users matching the filters", example = "42")
    long totalElements,
    @Schema(description = "Number of pages", example = "3")
    int totalPages
) {
    public static UserPageResponse from(ListUsersResult result) {
        return new UserPageResponse(
            result.items().stream().map(UserSummaryResponse::from).toList(),
            result.page(), result.size(), result.totalElements(), result.totalPages());
    }
}
