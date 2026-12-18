package com.aiplatform.middleware.application.port.in.user;

import java.time.Duration;

/** An email change confirmation was sent too recently. */
public class EmailChangeRequestTooSoonException extends RuntimeException {

    private final Duration retryAfter;

    public EmailChangeRequestTooSoonException(Duration retryAfter) {
        super("Email change requested too recently, retry in " + retryAfter.toSeconds() + "s");
        this.retryAfter = retryAfter;
    }

    public Duration getRetryAfter() {
        return retryAfter;
    }
}
