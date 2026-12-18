package com.aiplatform.middleware.application.port.in.organization.invitation.revoke;

public interface RevokeOrganizationInvitationUseCase {

    /** Idempotent: revoking an invitation that is no longer pending does nothing. */
    void execute(RevokeOrganizationInvitationCommand command);
}
