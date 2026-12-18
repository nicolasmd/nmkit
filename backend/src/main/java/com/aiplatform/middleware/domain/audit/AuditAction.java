package com.aiplatform.middleware.domain.audit;

/**
 * What happened. Platform administration actions and sensitive account
 * events; an action that changed nothing is never recorded.
 */
public enum AuditAction {
    USER_SUSPENDED,
    USER_UNSUSPENDED,
    PLATFORM_ADMIN_GRANTED,
    PLATFORM_ADMIN_REVOKED,
    /** Granted at startup from the configuration (no actor). */
    PLATFORM_ADMIN_BOOTSTRAPPED,
    ORGANIZATION_SUSPENDED,
    ORGANIZATION_UNSUSPENDED,
    ONBOARDING_EMAIL_CREATED,
    ONBOARDING_EMAIL_UPDATED,
    ONBOARDING_EMAIL_ACTIVATED,
    ONBOARDING_EMAIL_PAUSED,
    ONBOARDING_EMAIL_ARCHIVED,
    ONBOARDING_EMAIL_TEST_SENT,
    /** Changed by the account owner, knowing the current password. */
    PASSWORD_CHANGED,
    /** Changed through a reset link (no actor: the requester is not logged in). */
    PASSWORD_RESET,
    EMAIL_CHANGED,
    /** Too many failed logins: the typed email or the client IP is locked. */
    LOGIN_LOCKED
}
