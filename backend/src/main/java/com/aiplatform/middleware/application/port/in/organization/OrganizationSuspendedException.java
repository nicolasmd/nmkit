package com.aiplatform.middleware.application.port.in.organization;

import com.aiplatform.middleware.domain.organization.OrganizationId;

/**
 * Thrown when an administrator of an organization tries to modify it while a
 * platform administrator has suspended it. Reading stays allowed, so members
 * can see the {@code SUSPENDED} status.
 */
public class OrganizationSuspendedException extends RuntimeException {

    public OrganizationSuspendedException(OrganizationId organizationId) {
        super("Organization " + organizationId.value() + " is suspended");
    }
}
