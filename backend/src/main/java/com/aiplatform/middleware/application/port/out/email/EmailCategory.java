package com.aiplatform.middleware.application.port.out.email;

/** Legal nature of an email, which decides how it is sent. */
public enum EmailCategory {

    /** Required by the service (verification, security): always sent, no unsubscribe link. */
    TRANSACTIONAL,

    /**
     * Not required by the service (onboarding sequence...): only sent to users
     * who did not opt out, always with an unsubscribe link and the
     * {@code List-Unsubscribe} headers.
     */
    MARKETING
}
