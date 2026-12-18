package com.aiplatform.middleware.application.port.in.organization;

import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * Thrown when a member use case targets a user who is not a member
 * (active or suspended) of the organization.
 */
public class OrganizationMemberNotFoundException extends RuntimeException {

    public OrganizationMemberNotFoundException(OrganizationId organizationId, UserId userId) {
        super("User " + userId.value() + " is not a member of organization " + organizationId.value());
    }
}
