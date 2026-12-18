package com.aiplatform.middleware.infrastructure.adapter.out.email.outbox;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * One email waiting for (or done with) delivery. Pure infrastructure:
 * the application only sees {@code EmailOutbox.enqueue}.
 */
@Entity
@Table(name = "email_outbox")
public class EmailOutboxJpaEntity {

    static final int LAST_ERROR_MAX_LENGTH = 1000;

    @Id
    private UUID id;

    @Column(nullable = false, length = 320)
    private String recipient;

    @Column(nullable = false, length = 100)
    private String template;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private Map<String, String> params;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EmailOutboxStatus status;

    @Column(nullable = false)
    private int attempts;

    @Column(nullable = false)
    private Instant nextAttemptAt;

    @Column(length = LAST_ERROR_MAX_LENGTH)
    private String lastError;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant sentAt;

    protected EmailOutboxJpaEntity() {
    }

    static EmailOutboxJpaEntity pending(
        String recipient,
        String template,
        Map<String, String> params,
        Instant now
    ) {
        EmailOutboxJpaEntity entity = new EmailOutboxJpaEntity();
        entity.id = UUID.randomUUID();
        entity.recipient = recipient;
        entity.template = template;
        entity.params = Map.copyOf(params);
        entity.status = EmailOutboxStatus.PENDING;
        entity.attempts = 0;
        entity.nextAttemptAt = now;
        entity.createdAt = now;
        return entity;
    }

    /** Delivered: the parameters (possibly one-time tokens) are no longer needed. */
    void markSent(Instant now) {
        this.attempts++;
        this.status = EmailOutboxStatus.SENT;
        this.sentAt = now;
        this.params = Map.of();
        this.lastError = null;
    }

    /** Failed attempt: retry at {@code nextAttemptAt}, or give up if null. */
    void markAttemptFailed(String error, Instant nextAttemptAt) {
        this.attempts++;
        this.lastError = truncate(error);
        if (nextAttemptAt == null) {
            this.status = EmailOutboxStatus.FAILED;
        } else {
            this.nextAttemptAt = nextAttemptAt;
        }
    }

    private static String truncate(String error) {
        if (error == null || error.length() <= LAST_ERROR_MAX_LENGTH) {
            return error;
        }
        return error.substring(0, LAST_ERROR_MAX_LENGTH);
    }

    public UUID getId() { return id; }
    public String getRecipient() { return recipient; }
    public String getTemplate() { return template; }
    public Map<String, String> getParams() { return params; }
    public EmailOutboxStatus getStatus() { return status; }
    public int getAttempts() { return attempts; }
    public Instant getNextAttemptAt() { return nextAttemptAt; }
    public String getLastError() { return lastError; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getSentAt() { return sentAt; }
}
