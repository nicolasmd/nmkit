package com.aiplatform.middleware.application.port.in.user;

import java.time.Duration;

/** Too many failed logins for this email or from this IP address: login is locked for a while. */
public class TooManyLoginAttemptsException extends RuntimeException {

    private final Duration retryAfter;

    public TooManyLoginAttemptsException(Duration retryAfter) {
        super("Too many failed login attempts, retry in " + retryAfter.toSeconds() + "s");
        this.retryAfter = retryAfter;
    }

    public Duration getRetryAfter() {
        return retryAfter;
    }
}
