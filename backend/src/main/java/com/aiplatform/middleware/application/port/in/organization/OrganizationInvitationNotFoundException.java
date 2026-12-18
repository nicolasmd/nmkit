package com.aiplatform.middleware.application.port.in.organization;

import com.aiplatform.middleware.domain.invitation.OrganizationInvitationId;
import com.aiplatform.middleware.domain.organization.OrganizationId;

/** Thrown when an administrator targets an invitation that does not belong to the organization. */
public class OrganizationInvitationNotFoundException extends RuntimeException {

    public OrganizationInvitationNotFoundException(OrganizationId organizationId, OrganizationInvitationId invitationId) {
        super("Invitation " + invitationId.value() + " not found in organization " + organizationId.value());
    }
}
