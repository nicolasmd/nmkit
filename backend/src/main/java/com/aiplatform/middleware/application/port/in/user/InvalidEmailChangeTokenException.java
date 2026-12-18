package com.aiplatform.middleware.application.port.in.user;

/** The email change confirmation link is unknown, already used, replaced by a newer one, or expired. */
public class InvalidEmailChangeTokenException extends RuntimeException {

    public enum Reason {
        /** Unknown token: mistyped, already used, or replaced by a newer request. */
        INVALID,
        /** Valid token, but too old: the user must ask for a new link. */
        EXPIRED
    }

    private final Reason reason;

    public InvalidEmailChangeTokenException(Reason reason) {
        super("Email change token rejected: " + reason);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
