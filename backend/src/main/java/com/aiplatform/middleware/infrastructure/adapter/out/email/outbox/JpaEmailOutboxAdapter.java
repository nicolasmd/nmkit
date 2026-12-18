package com.aiplatform.middleware.infrastructure.adapter.out.email.outbox;

import java.time.Clock;

import com.aiplatform.middleware.application.port.out.email.EmailMessage;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;

/**
 * Stores the message in {@code email_outbox}. No transaction of its own:
 * it joins the calling use case's transaction, which is the whole point.
 */
public class JpaEmailOutboxAdapter implements EmailOutbox {

    private final EmailOutboxJpaRepository repository;
    private final Clock clock;

    public JpaEmailOutboxAdapter(EmailOutboxJpaRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    public void enqueue(EmailMessage message) {
        repository.save(EmailOutboxJpaEntity.pending(
            message.to().value(),
            message.template().name(),
            message.params(),
            clock.instant()
        ));
    }
}
