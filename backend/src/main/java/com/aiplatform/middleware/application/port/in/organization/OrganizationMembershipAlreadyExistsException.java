package com.aiplatform.middleware.application.port.in.organization;

import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * Thrown by the add-member use case when the user is already a member
 * of the organization.
 */
public class OrganizationMembershipAlreadyExistsException extends RuntimeException {

    public OrganizationMembershipAlreadyExistsException(
        OrganizationId organizationId,
        UserId userId
    ) {
        super("User " + userId.value()
            + " is already a member of organization " + organizationId.value());
    }
}
