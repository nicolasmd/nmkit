package com.aiplatform.middleware.application.port.in.organization;

import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * Thrown when a change would leave the organization without any active
 * administrator (demoting or suspending the last one).
 */
public class LastOrganizationAdministratorException extends RuntimeException {

    public LastOrganizationAdministratorException(OrganizationId organizationId, UserId userId) {
        super("User " + userId.value() + " is the last active administrator of organization "
            + organizationId.value());
    }
}
