package com.aiplatform.middleware.application.port.in.organization;

import com.aiplatform.middleware.domain.organization.OrganizationId;

/**
 * Thrown when a use case targets an organization that does not exist.
 */
public class OrganizationNotFoundException extends RuntimeException {

    public OrganizationNotFoundException(OrganizationId organizationId) {
        super("Organization not found: " + organizationId.value());
    }
}
