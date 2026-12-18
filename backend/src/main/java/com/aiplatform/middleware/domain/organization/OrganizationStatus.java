package com.aiplatform.middleware.domain.organization;

public enum OrganizationStatus {
    /** In service. Set by the organization's administrators. */
    ACTIVE,
    /** Out of service by choice of the organization's administrators (initial status). */
    INACTIVE,
    /**
     * Blocked by a platform administrator. The organization's administrators
     * can no longer modify it; only a platform administrator can lift it.
     */
    SUSPENDED
}
