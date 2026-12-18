package com.aiplatform.middleware.infrastructure.adapter.in.web.invitation;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

import com.aiplatform.middleware.application.port.in.organization.invitation.OrganizationInvitationView;

@Schema(description = "Pending invitations of an organization")
public record GetOrganizationInvitationsResponse(
    @Schema(description = "Pending invitations, expired ones included, newest first")
    List<OrganizationInvitationResponse> invitations
) {
    public static GetOrganizationInvitationsResponse from(List<OrganizationInvitationView> views) {
        return new GetOrganizationInvitationsResponse(
            views.stream().map(OrganizationInvitationResponse::from).toList()
        );
    }
}
