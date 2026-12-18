package com.aiplatform.middleware.application.port.in.organization;

import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * Thrown when an active member of an organization attempts an action that
 * their role does not allow (e.g. a MEMBER renaming the organization).
 * <p>
 * Non-members get {@link OrganizationNotFoundException} instead, so that the
 * existence of the organization is not revealed to them.
 */
public class OrganizationAccessDeniedException extends RuntimeException {

    public OrganizationAccessDeniedException(OrganizationId organizationId, UserId userId) {
        super("User " + userId.value() + " is not allowed to manage organization " + organizationId.value());
    }
}
