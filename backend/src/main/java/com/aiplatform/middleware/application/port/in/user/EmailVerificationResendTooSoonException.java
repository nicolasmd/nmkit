package com.aiplatform.middleware.application.port.in.user;

import java.time.Duration;

/** A verification email was sent too recently. */
public class EmailVerificationResendTooSoonException extends RuntimeException {

    private final Duration retryAfter;

    public EmailVerificationResendTooSoonException(Duration retryAfter) {
        super("Verification email sent too recently, retry in " + retryAfter.toSeconds() + "s");
        this.retryAfter = retryAfter;
    }

    public Duration getRetryAfter() {
        return retryAfter;
    }
}
