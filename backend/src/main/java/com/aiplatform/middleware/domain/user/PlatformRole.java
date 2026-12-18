package com.aiplatform.middleware.domain.user;

/**
 * Platform-wide role, independent from any organization.
 * <p>
 * A platform administrator operates the platform itself (suspending an
 * organization, listing every organization...) through dedicated admin use
 * cases. It grants no implicit right inside an organization: organization
 * rules still go through organization memberships.
 */
public enum PlatformRole {
    PLATFORM_ADMIN
}
