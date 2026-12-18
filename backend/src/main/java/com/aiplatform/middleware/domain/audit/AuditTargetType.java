package com.aiplatform.middleware.domain.audit;

/** Kind of object an audit event is about; the target id is read accordingly. */
public enum AuditTargetType {
    /** Target id: user id. */
    USER,
    /** Target id: organization id. */
    ORGANIZATION,
    /** Target id: onboarding email id. */
    ONBOARDING_EMAIL,
    /** Target id: the email typed at login or the client IP (no account may exist). */
    LOGIN
}
