package com.aiplatform.middleware.application.port.in.organization.invitation.list;

import java.util.List;

import com.aiplatform.middleware.application.port.in.organization.invitation.OrganizationInvitationView;

public interface GetOrganizationInvitationsUseCase {

    /** Pending invitations, expired ones included, newest first. */
    List<OrganizationInvitationView> execute(GetOrganizationInvitationsQuery query);
}
