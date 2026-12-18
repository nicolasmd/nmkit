package com.aiplatform.middleware.domain.user;

/**
 * {@code INACTIVE}: account closed (reserved for a closure by its owner).
 * {@code SUSPENDED}: blocked by a platform administrator, can be lifted.
 * Only {@code ACTIVE} accounts can log in.
 */
public enum UserStatus {
    ACTIVE,
    INACTIVE,
    SUSPENDED
}
