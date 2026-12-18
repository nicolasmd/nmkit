package com.aiplatform.middleware.application.port.in.user;

import com.aiplatform.middleware.domain.user.UserId;

/** The action requires a verified email address. */
public class EmailNotVerifiedException extends RuntimeException {

    public EmailNotVerifiedException(UserId userId) {
        super("Email not verified for user " + userId.value());
    }
}
