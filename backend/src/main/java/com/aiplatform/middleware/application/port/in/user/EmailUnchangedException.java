package com.aiplatform.middleware.application.port.in.user;

import com.aiplatform.middleware.domain.user.UserId;

/** The new email address requested is already the user's address. */
public class EmailUnchangedException extends RuntimeException {

    public EmailUnchangedException(UserId userId) {
        super("New email is the current email of user " + userId.value());
    }
}
