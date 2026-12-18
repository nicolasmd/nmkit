package com.aiplatform.middleware.application.port.in.user.verifyemail;

import java.util.Objects;

/** @param token the raw token from the verification link */
public record VerifyEmailCommand(String token) {

    public VerifyEmailCommand {
        Objects.requireNonNull(token, "Token is required");
    }
}
