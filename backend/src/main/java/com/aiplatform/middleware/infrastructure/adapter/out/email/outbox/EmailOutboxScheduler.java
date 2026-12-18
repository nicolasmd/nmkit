package com.aiplatform.middleware.infrastructure.adapter.out.email.outbox;

import org.springframework.scheduling.annotation.Scheduled;

/**
 * Polls the outbox. Kept apart from the dispatcher so it can be switched off
 * ({@code app.email.outbox.dispatcher.enabled=false}) while the dispatcher
 * stays callable, e.g. by tests.
 */
public class EmailOutboxScheduler {

    private final EmailOutboxDispatcher dispatcher;

    public EmailOutboxScheduler(EmailOutboxDispatcher dispatcher) {
        this.dispatcher = dispatcher;
    }

    @Scheduled(
        initialDelayString = "${app.email.outbox.poll-interval-ms:10000}",
        fixedDelayString = "${app.email.outbox.poll-interval-ms:10000}"
    )
    public void poll() {
        dispatcher.dispatchPending();
    }
}
