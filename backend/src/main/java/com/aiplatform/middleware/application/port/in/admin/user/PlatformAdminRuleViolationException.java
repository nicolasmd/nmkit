package com.aiplatform.middleware.application.port.in.admin.user;

import java.util.Objects;

/**
 * A user administration action refused by a safety rule (HTTP 409).
 */
public class PlatformAdminRuleViolationException extends RuntimeException {

    public enum Reason {
        /** An administrator cannot suspend themselves or revoke their own role. */
        SELF_ACTION,
        /** The platform must keep at least one active administrator. */
        LAST_ACTIVE_ADMIN,
        /** Only an active account can become administrator or be suspended (not a closed one). */
        ACCOUNT_NOT_ACTIVE
    }

    private final Reason reason;

    public PlatformAdminRuleViolationException(Reason reason, String message) {
        super(message);
        this.reason = Objects.requireNonNull(reason);
    }

    public Reason getReason() {
        return reason;
    }
}
