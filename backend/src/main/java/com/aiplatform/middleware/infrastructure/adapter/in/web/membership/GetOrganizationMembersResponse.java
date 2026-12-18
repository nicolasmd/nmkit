package com.aiplatform.middleware.infrastructure.adapter.in.web.membership;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;

@Schema(description = "Members of an organization")
public record GetOrganizationMembersResponse(
    @Schema(description = "Members, active and suspended, ordered by membership date")
    List<OrganizationMemberResponse> members
) {
    public static GetOrganizationMembersResponse from(List<OrganizationMemberView> views) {
        return new GetOrganizationMembersResponse(
            views.stream()
                .map(OrganizationMemberResponse::from)
                .toList()
        );
    }
}
