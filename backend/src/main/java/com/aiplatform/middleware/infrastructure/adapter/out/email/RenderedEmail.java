package com.aiplatform.middleware.infrastructure.adapter.out.email;

import java.util.Objects;
import java.util.Optional;

/**
 * A ready-to-send email: both an HTML and a plain-text body (multipart/alternative).
 *
 * @param listUnsubscribeUrl marketing emails only (else null): one-click unsubscribe
 *                           URL for the {@code List-Unsubscribe} headers (RFC 8058)
 */
public record RenderedEmail(String to, String subject, String htmlBody, String textBody, String listUnsubscribeUrl) {

    public RenderedEmail {
        Objects.requireNonNull(to);
        Objects.requireNonNull(subject);
        Objects.requireNonNull(htmlBody);
        Objects.requireNonNull(textBody);
    }

    /** Transactional email: no unsubscribe headers. */
    public RenderedEmail(String to, String subject, String htmlBody, String textBody) {
        this(to, subject, htmlBody, textBody, null);
    }

    public Optional<String> listUnsubscribe() {
        return Optional.ofNullable(listUnsubscribeUrl);
    }
}
