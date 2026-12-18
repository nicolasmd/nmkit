package com.aiplatform.middleware.application.port.in.organization;

import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * Thrown when an administrator tries to suspend their own membership:
 * they would lose access with no way back on their own.
 */
public class CannotSuspendYourselfException extends RuntimeException {

    public CannotSuspendYourselfException(OrganizationId organizationId, UserId userId) {
        super("User " + userId.value() + " cannot suspend their own membership in organization "
            + organizationId.value());
    }
}
