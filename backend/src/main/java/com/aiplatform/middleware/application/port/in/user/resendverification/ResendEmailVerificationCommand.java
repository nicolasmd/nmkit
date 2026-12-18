package com.aiplatform.middleware.application.port.in.user.resendverification;

import java.util.Objects;

import com.aiplatform.middleware.domain.user.UserId;

public record ResendEmailVerificationCommand(UserId userId) {

    public ResendEmailVerificationCommand {
        Objects.requireNonNull(userId, "User is required");
    }
}
