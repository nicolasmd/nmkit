package com.aiplatform.middleware.application.port.in.organization.invitation.create;

import com.aiplatform.middleware.application.port.in.organization.invitation.OrganizationInvitationView;

public interface CreateOrganizationInvitationUseCase {

    OrganizationInvitationView execute(CreateOrganizationInvitationCommand command);
}
