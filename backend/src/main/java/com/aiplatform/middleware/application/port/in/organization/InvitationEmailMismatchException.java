package com.aiplatform.middleware.application.port.in.organization;

import com.aiplatform.middleware.domain.user.UserId;

/**
 * Thrown when a logged-in user tries to accept an invitation sent to
 * another email address than the one of their account.
 */
public class InvitationEmailMismatchException extends RuntimeException {

    public InvitationEmailMismatchException(UserId userId) {
        super("The invitation was sent to another email than the one of user " + userId.value());
    }
}
