package com.aiplatform.middleware.application.port.in.user;

/** The verification link is unknown, already replaced by a newer one, or expired. */
public class InvalidEmailVerificationTokenException extends RuntimeException {

    public enum Reason {
        /** Unknown token: mistyped, or invalidated by a resend. */
        INVALID,
        /** Valid token, but too old: the user must ask for a new link. */
        EXPIRED
    }

    private final Reason reason;

    public InvalidEmailVerificationTokenException(Reason reason) {
        super("Email verification token rejected: " + reason);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
