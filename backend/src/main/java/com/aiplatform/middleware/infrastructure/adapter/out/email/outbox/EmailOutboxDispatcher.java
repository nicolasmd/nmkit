package com.aiplatform.middleware.infrastructure.adapter.out.email.outbox;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.infrastructure.adapter.out.email.EmailSender;
import com.aiplatform.middleware.infrastructure.adapter.out.email.RenderedEmail;
import com.aiplatform.middleware.infrastructure.adapter.out.email.template.ThymeleafEmailRenderer;

/**
 * Delivers the due PENDING emails of the outbox.
 *
 * <p>Each email is handled in its own short transaction: lock one row
 * ({@code FOR UPDATE SKIP LOCKED}), render, send, record the outcome.
 * Several instances can run it at the same time without sending an email twice.
 *
 * <p>Delivery is at-least-once: if the process dies after the SMTP server
 * accepted the email but before the commit, it is sent again on the next run.
 *
 * <p>A failed attempt is retried with an exponential backoff
 * (initial, ×2, ×4…); after {@code maxAttempts} attempts the email is FAILED.
 * Logs never contain the recipient address or the parameters.
 */
public class EmailOutboxDispatcher {

    private static final Logger log = LoggerFactory.getLogger(EmailOutboxDispatcher.class);

    private final EmailOutboxJpaRepository repository;
    private final ThymeleafEmailRenderer renderer;
    private final EmailSender sender;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;
    private final int maxAttempts;
    private final Duration initialBackoff;
    private final int batchSize;

    public EmailOutboxDispatcher(
        EmailOutboxJpaRepository repository,
        ThymeleafEmailRenderer renderer,
        EmailSender sender,
        TransactionTemplate transactionTemplate,
        Clock clock,
        int maxAttempts,
        Duration initialBackoff,
        int batchSize
    ) {
        if (maxAttempts < 1 || batchSize < 1) {
            throw new IllegalArgumentException("maxAttempts and batchSize must be positive");
        }
        this.repository = repository;
        this.renderer = renderer;
        this.sender = sender;
        this.transactionTemplate = transactionTemplate;
        this.clock = clock;
        this.maxAttempts = maxAttempts;
        this.initialBackoff = initialBackoff;
        this.batchSize = batchSize;
    }

    /**
     * Processes up to {@code batchSize} due emails.
     *
     * @return the number of emails processed (sent or failed)
     */
    public int dispatchPending() {
        int processed = 0;
        while (processed < batchSize && Boolean.TRUE.equals(transactionTemplate.execute(status -> dispatchNext()))) {
            processed++;
        }
        return processed;
    }

    /** @return false when there is nothing left to send */
    private boolean dispatchNext() {
        Optional<EmailOutboxJpaEntity> next = repository.lockNextDue(clock.instant());
        if (next.isEmpty()) {
            return false;
        }

        EmailOutboxJpaEntity email = next.get();
        try {
            RenderedEmail rendered = renderer.render(email.getRecipient(), email.getTemplate(), email.getParams());
            sender.send(rendered);
            email.markSent(clock.instant());
            log.info("Email {} ({}) sent", email.getId(), email.getTemplate());
        } catch (RuntimeException e) {
            recordFailure(email, e);
        }
        // Managed entity: changes are flushed on commit
        return true;
    }

    private void recordFailure(EmailOutboxJpaEntity email, RuntimeException error) {
        int attempt = email.getAttempts() + 1;
        Instant retryAt = attempt >= maxAttempts
            ? null
            : clock.instant().plus(initialBackoff.multipliedBy(1L << (attempt - 1)));

        email.markAttemptFailed(describe(error), retryAt);

        if (retryAt == null) {
            log.error("Email {} ({}) FAILED after {} attempts: {}",
                email.getId(), email.getTemplate(), attempt, error.getClass().getName());
        } else {
            log.warn("Email {} ({}) attempt {}/{} failed ({}), retry at {}",
                email.getId(), email.getTemplate(), attempt, maxAttempts, error.getClass().getName(), retryAt);
        }
    }

    private static String describe(Throwable error) {
        Throwable root = error;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String description = error.getClass().getName() + ": " + error.getMessage();
        if (root != error) {
            description += " / caused by " + root.getClass().getName() + ": " + root.getMessage();
        }
        return description;
    }
}
