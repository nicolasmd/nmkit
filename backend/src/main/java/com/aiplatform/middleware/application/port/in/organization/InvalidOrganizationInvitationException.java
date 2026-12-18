package com.aiplatform.middleware.application.port.in.organization;

/**
 * Thrown when an invitation link cannot be used: unknown token, invitation
 * revoked or already accepted ({@link Reason#INVALID}), or expired
 * ({@link Reason#EXPIRED}).
 */
public class InvalidOrganizationInvitationException extends RuntimeException {

    public enum Reason {
        INVALID,
        EXPIRED
    }

    private final Reason reason;

    public InvalidOrganizationInvitationException(Reason reason) {
        super("Invalid organization invitation: " + reason);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
