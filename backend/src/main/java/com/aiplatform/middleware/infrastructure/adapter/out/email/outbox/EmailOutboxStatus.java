package com.aiplatform.middleware.infrastructure.adapter.out.email.outbox;

public enum EmailOutboxStatus {
    /** Waiting for its first or next attempt. */
    PENDING,
    /** Accepted by the SMTP server. */
    SENT,
    /** Gave up after the maximum number of attempts. */
    FAILED
}
