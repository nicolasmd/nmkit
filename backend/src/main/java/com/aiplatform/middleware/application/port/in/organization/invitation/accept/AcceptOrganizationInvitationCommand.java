package com.aiplatform.middleware.application.port.in.organization.invitation.accept;

import java.util.Objects;

import com.aiplatform.middleware.domain.user.UserId;

/**
 * @param token       raw token received in the invitation email
 * @param requesterId logged-in user accepting; their email must be the invited one
 */
public record AcceptOrganizationInvitationCommand(String token, UserId requesterId) {

    public AcceptOrganizationInvitationCommand {
        Objects.requireNonNull(token);
        Objects.requireNonNull(requesterId);
    }

    /** Never logs the token: it grants access to the invitation. */
    @Override
    public String toString() {
        return "AcceptOrganizationInvitationCommand[token=***, requesterId=" + requesterId + "]";
    }
}
