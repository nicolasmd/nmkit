package com.aiplatform.middleware.application.port.in.user;

import com.aiplatform.middleware.domain.user.UserId;

/**
 * Thrown by the change-password use case when the current password
 * provided by the user does not match the stored one.
 */
public class InvalidCurrentPasswordException extends RuntimeException {

    public InvalidCurrentPasswordException(UserId userId) {
        super("Current password does not match for user " + userId.value());
    }
}
