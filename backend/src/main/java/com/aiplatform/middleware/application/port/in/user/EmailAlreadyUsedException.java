package com.aiplatform.middleware.application.port.in.user;

import com.aiplatform.middleware.domain.user.Email;

/**
 * Thrown by the create-user use case when another user already owns the email.
 */
public class EmailAlreadyUsedException extends RuntimeException {

    public EmailAlreadyUsedException(Email email) {
        super("Email already used: " + email.value());
    }
}
