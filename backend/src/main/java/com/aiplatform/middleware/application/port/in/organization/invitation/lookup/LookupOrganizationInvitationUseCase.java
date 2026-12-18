package com.aiplatform.middleware.application.port.in.organization.invitation.lookup;

public interface LookupOrganizationInvitationUseCase {

    /**
     * @throws com.aiplatform.middleware.application.port.in.organization.InvalidOrganizationInvitationException
     *         if the token is unknown, or the invitation is expired or no longer pending
     */
    OrganizationInvitationDetails execute(LookupOrganizationInvitationQuery query);
}
