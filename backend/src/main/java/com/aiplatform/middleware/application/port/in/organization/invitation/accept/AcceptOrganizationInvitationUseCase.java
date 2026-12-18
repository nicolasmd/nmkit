package com.aiplatform.middleware.application.port.in.organization.invitation.accept;

import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;

public interface AcceptOrganizationInvitationUseCase {

    /** @return the membership of the requester in the organization */
    OrganizationMemberView execute(AcceptOrganizationInvitationCommand command);
}
