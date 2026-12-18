package com.aiplatform.middleware.domain.security;

/** What a login attempt counter is about. */
public enum LoginAttemptKeyType {
    /** Failures for one email address, whether an account exists for it or not. */
    ACCOUNT,
    /** Failures from one client IP address, all emails included. */
    IP
}
