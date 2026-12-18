package com.aiplatform.middleware.infrastructure.adapter.out.email;

/**
 * Transport used by the outbox dispatcher. Infrastructure-internal:
 * use cases never send directly, they enqueue through {@code EmailOutbox}.
 */
public interface EmailSender {

    /** Throws on any delivery failure, so the dispatcher can retry. */
    void send(RenderedEmail email);
}
