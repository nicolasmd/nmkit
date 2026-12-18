package com.aiplatform.middleware.application.port.in.admin;

import com.aiplatform.middleware.domain.user.UserId;

/**
 * Thrown when a user who is not an active platform administrator calls a
 * platform administration use case.
 */
public class PlatformAccessDeniedException extends RuntimeException {

    public PlatformAccessDeniedException(UserId userId) {
        super("User " + userId.value() + " is not a platform administrator");
    }
}
