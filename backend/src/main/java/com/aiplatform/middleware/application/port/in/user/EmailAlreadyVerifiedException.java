package com.aiplatform.middleware.application.port.in.user;

import com.aiplatform.middleware.domain.user.UserId;

public class EmailAlreadyVerifiedException extends RuntimeException {

    public EmailAlreadyVerifiedException(UserId userId) {
        super("Email already verified for user " + userId.value());
    }
}
